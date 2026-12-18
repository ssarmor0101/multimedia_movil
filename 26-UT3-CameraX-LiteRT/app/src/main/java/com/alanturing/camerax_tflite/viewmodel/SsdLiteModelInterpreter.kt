package com.alanturing.camerax_tflite.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import androidx.annotation.RawRes
import androidx.core.graphics.scale
import com.alanturing.camerax_tflite.R
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/** Resultado de detectar un objeto: etiqueta, probabilidad (score) y rectángulo delimitador (caja normalizada). */
data class Deteccion(
    val etiqueta: String,
    val probabilidad: Float,
    val caja: RectF
)

/**
 * Envuelve el intérprete de LiteRT (TensorFlow Lite) que ejecuta el modelo de detección de objetos SSDLite (MobileNetV3).
 *
 * Soporta tanto modelos con 1 salida (como los exportados desde PyTorch/Torchvision)
 * como modelos con 4 salidas (TensorFlow Object Detection API).
 */
class SsdLiteModelInterpreter(context: Context) : AutoCloseable {

    private val interpreter: Interpreter = Interpreter(
        cargarModelo(context, R.raw.ssdlite_mobilenetv3_320_fp16),
        Interpreter.Options().setNumThreads(4),
    )

    private val formaEntrada = interpreter.getInputTensor(0).shape()
    private val altoEntrada = if (formaEntrada.size >= 2) formaEntrada[1] else 320
    private val anchoEntrada = if (formaEntrada.size >= 3) formaEntrada[2] else 320

    private val etiquetas: List<String> = cargarEtiquetas(context)

    init {
        Log.d(TAG, "Modelo SSDLite cargado. Forma de entrada: ${formaEntrada.contentToString()}")
        Log.d(TAG, "Número de salidas: ${interpreter.outputTensorCount}")
        for (i in 0 until interpreter.outputTensorCount) {
            val tensor = interpreter.getOutputTensor(i)
            Log.d(TAG, "Salida $i: nombre=${tensor.name()}, forma=${tensor.shape().contentToString()}, tipo=${tensor.dataType()}")
        }
    }

    /**
     * Detecta objetos en el [bitmap] dado y devuelve una lista de detecciones filtradas por confianza.
     */
    @Synchronized
    fun detectar(bitmap: Bitmap): List<Deteccion> {
        val entrada = preprocesar(bitmap)
        val outputCount = interpreter.outputTensorCount
        val detecciones = mutableListOf<Deteccion>()

        Log.d(TAG, "Iniciando detección. outputCount = $outputCount")

        if (outputCount == 1) {
            val outputTensor = interpreter.getOutputTensor(0)
            val shape = outputTensor.shape()
            Log.d(TAG, "Forma de salida única: ${shape.contentToString()}")

            // Caso habitual de PyTorch/Torchvision SSDLite exportado a TFLite: [1, N, 6]
            val numDetections = if (shape.size >= 2) shape[1] else 10
            val outputCols = if (shape.size >= 3) shape[2] else 6
            val outputArray = Array(1) { Array(numDetections) { FloatArray(outputCols) } }

            try {
                interpreter.run(entrada, outputArray)
                for (i in 0 until numDetections) {
                    val detection = outputArray[0][i]
                    if (detection.size >= 6) {
                        val v0 = detection[0] // xmin o ymin
                        val v1 = detection[1] // ymin o xmin
                        val v2 = detection[2] // xmax o ymax
                        val v3 = detection[3] // ymax o xmax
                        val score = detection[4]
                        val classIndex = detection[5].toInt()

                        if (score > 0) { // Umbral de confianza 25%
                            val left = if (v0 <= 1f) v0 else v0 / anchoEntrada
                            val top = if (v1 <= 1f) v1 else v1 / altoEntrada
                            val right = if (v2 <= 1f) v2 else v2 / anchoEntrada
                            val bottom = if (v3 <= 1f) v3 else v3 / altoEntrada

                            val label = etiquetas.getOrNull(classIndex) ?: "Objeto #$classIndex"
                            detecciones.add(Deteccion(label, score, RectF(left, top, right, bottom)))
                            Log.d(TAG, "Detectado (1 salida): $label (${(score * 100).toInt()}%) en [$left, $top, $right, $bottom]")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error procesando salida única de SSDLite", e)
            }
        } else {
            // Formato estándar de TensorFlow Object Detection API (4 salidas: locations, classes, scores, num_detections)
            val scoresTensor = if (outputCount >= 3) interpreter.getOutputTensor(2) else null
            val maxDetections = if (scoresTensor != null && scoresTensor.shape().size > 1) {
                scoresTensor.shape()[1]
            } else {
                10
            }

        val locations = Array(1) { Array(maxDetections) { FloatArray(4) } }
        val classes = Array(1) { FloatArray(maxDetections) }
        val scores = Array(1) { FloatArray(maxDetections) }
        val numDetections = Array(1) { FloatArray(1) }

        val outputs = mutableMapOf<Int, Any>(
            0 to locations,
            1 to classes,
            2 to scores,
            3 to numDetections
        )

        try {
            interpreter.runForMultipleInputsOutputs(arrayOf(entrada), outputs)
            val count = numDetections[0][0].toInt().coerceIn(0, maxDetections)
            Log.d(TAG, "Num detecciones (4 salidas): $count (max: $maxDetections)")
            for (i in 0 until maxDetections) {
                if (scores[0][i] > 0.05f) {
                    Log.d(TAG, "Candidato 4-out $i: clase=${classes[0][i]}, score=${scores[0][i]}")
                }
            }

            for (i in 0 until count) {
                val score = scores[0][i]
                if (score > 0.25f) { // Umbral de confianza 25%
                    val classIndex = classes[0][i].toInt()
                    val label = etiquetas.getOrNull(classIndex) ?: "Objeto #$classIndex"
                    val box = locations[0][i] // [ymin, xmin, ymax, xmax]
                    val rect = RectF(box[1], box[0], box[3], box[2]) // [left, top, right, bottom]
                    detecciones.add(Deteccion(label, score, rect))
                    Log.d(TAG, "Detectado (4 salidas): $label (${(score * 100).toInt()}%)")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error procesando 4 salidas de SSDLite", e)
        }
    }

        Log.d(TAG, "Total detecciones finales: ${detecciones.size}")
        return detecciones
    }

    private fun preprocesar(bitmap: Bitmap): ByteBuffer {
        val escalado = bitmap.scale(anchoEntrada, altoEntrada)
        val pixeles = IntArray(anchoEntrada * altoEntrada)
        escalado.getPixels(pixeles, 0, anchoEntrada, 0, 0, anchoEntrada, altoEntrada)

        val buffer = ByteBuffer.allocateDirect(4 * 3 * pixeles.size)
            .order(ByteOrder.nativeOrder())
        for (pixel in pixeles) {
            val rojo = (pixel shr 16) and 0xFF
            val verde = (pixel shr 8) and 0xFF
            val azul = pixel and 0xFF
            buffer.putFloat(rojo / MAX_CANAL)
            buffer.putFloat(verde / MAX_CANAL)
            buffer.putFloat(azul / MAX_CANAL)
        }
        buffer.rewind()
        return buffer
    }

    @Synchronized
    override fun close() {
        interpreter.close()
    }

    companion object {
        private const val TAG = "SsdLiteModelInterpreter"
        private const val MAX_CANAL = 255f

        private fun cargarModelo(context: Context, @RawRes idModelo: Int): MappedByteBuffer =
            context.resources.openRawResourceFd(idModelo).use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { flujo ->
                    flujo.channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        descriptor.startOffset,
                        descriptor.length,
                    )
                }
            }

        private fun cargarEtiquetas(context: Context): List<String> =
            try {
                context.resources.openRawResource(R.raw.coco_labels)
                    .bufferedReader()
                    .useLines { lineas -> lineas.toList() }
            } catch (e: Exception) {
                emptyList()
            }
    }
}
