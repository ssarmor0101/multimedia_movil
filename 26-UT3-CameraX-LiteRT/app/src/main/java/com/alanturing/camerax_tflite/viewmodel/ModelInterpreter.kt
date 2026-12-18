package com.alanturing.camerax_tflite.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.RawRes
import androidx.core.graphics.scale
import com.alanturing.camerax_tflite.R
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp

/** Resultado: el objeto detectado con más confianza y su probabilidad (entre 0 y 1). */
data class Prediccion(val etiqueta: String, val probabilidad: Float)

/**
 * Envuelve el intérprete de LiteRT que ejecuta el modelo.
 *
 * El modelo es SSDLite + MobileNetV3 (entrada de 320x320, pesos en float16): un modelo de
 * DETECCIÓN DE OBJETOS entrenado con COCO (80 tipos de objetos cotidianos: personas, gatos,
 * tazas, móviles, coches...). A diferencia de un clasificador, que da UNA respuesta para toda
 * la imagen, un detector busca objetos en muchas posiciones de la imagen a la vez.
 *
 * - Entrada: forma [1, 3, 320, 320] -> formato "NCHW" (canal primero, el de PyTorch): primero
 *   van TODOS los valores rojos, luego todos los verdes y luego todos los azules. Cada valor se
 *   normaliza al rango [-1, 1]: (canal / 127,5) - 1.
 * - Salida: 12 tensores, por parejas, uno por cada "rejilla" de tamaño 20x20, 10x10, 5x5, 3x3,
 *   2x2 y 1x1 (rejillas finas para objetos pequeños, gruesas para objetos grandes):
 *     · [1, 546, alto, ancho] -> puntuaciones: en cada celda hay 6 "anclas" (cajas candidatas
 *       de distintas formas) x 91 clases = 546 valores (logits).
 *     · [1, 24, alto, ancho]  -> 6 anclas x 4 números para ajustar cada caja. No los usamos,
 *       porque solo mostramos QUÉ objeto hay, no DÓNDE está.
 *
 * Implementa [AutoCloseable] porque el intérprete reserva memoria nativa que hay que liberar.
 */
class ModelInterpreter(context: Context) : AutoCloseable {

    private val interpreter: Interpreter = Interpreter(
        // CAMBIO 1: nombre del nuevo modelo tal y como aparece en `res/raw`
        cargarModelo(context, R.raw.ssdlite_mobilenetv3_320_fp16),
        Interpreter.Options().setNumThreads(4),
    )

    // CAMBIO 2: la entrada es [1, 3, alto, ancho] (canales en la posición 1, no en la 3)
    private val formaEntrada = interpreter.getInputTensor(0).shape()
    private val altoEntrada = formaEntrada[2]
    private val anchoEntrada = formaEntrada[3]

    // 91 etiquetas de COCO: la 0 es el "fondo" (no hay objeto) y algunas son "N/A" (huecos que
    // dejó COCO al quitar categorías). La línea i del fichero es la clase i.
    private val etiquetas: List<String> = cargarEtiquetas(context)
    private val numClases = etiquetas.size

    // CAMBIO 3: de las 12 salidas, nos quedamos con las de puntuaciones: las que tienen
    // anclas x clases canales (546 = 6 x 91). Las de cajas (24 canales) se ignoran.
    private val salidasPuntuacion: List<Int> =
        (0 until interpreter.outputTensorCount).filter { i ->
            interpreter.getOutputTensor(i).shape()[1] % numClases == 0
        }

    /**
     * Detecta objetos en la imagen y devuelve el que tiene mayor probabilidad.
     * `@Synchronized`: el intérprete de LiteRT NO es seguro para usarse desde varios hilos.
     */
    @Synchronized
    fun clasificar(bitmap: Bitmap): Prediccion {
        val entrada = preprocesar(bitmap)

        // CAMBIO 4: hay varias salidas, así que se usa runForMultipleInputsOutputs con un
        // mapa "índice de salida -> buffer donde escribirla". Solo pedimos las que usamos.
        val salidas: Map<Int, ByteBuffer> = salidasPuntuacion.associateWith { i ->
            ByteBuffer.allocateDirect(interpreter.getOutputTensor(i).numBytes())
                .order(ByteOrder.nativeOrder())
        }
        interpreter.runForMultipleInputsOutputs(arrayOf(entrada), salidas)

        // CAMBIO 5: recorremos todas las celdas y anclas buscando la mejor detección
        var mejorClase = 0
        var mejorProbabilidad = 0f
        val logits = FloatArray(numClases)
        for ((i, buffer) in salidas) {
            buffer.rewind()
            val valores: FloatBuffer = buffer.asFloatBuffer()
            val forma = interpreter.getOutputTensor(i).shape() // [1, anclas*clases, alto, ancho]
            val numAnclas = forma[1] / numClases
            val celdas = forma[2] * forma[3]
            for (ancla in 0 until numAnclas) {
                for (celda in 0 until celdas) {
                    // Formato NCHW: el canal (ancla * numClases + clase) ocupa un bloque de
                    // `celdas` valores seguidos; dentro de él, la celda indica la posición
                    for (clase in 0 until numClases) {
                        logits[clase] = valores.get((ancla * numClases + clase) * celdas + celda)
                    }
                    // softmax convierte los 91 logits de esta caja en probabilidades que suman 1
                    val probabilidades = softmax(logits)
                    // Empezamos en 1 para saltarnos la clase 0, el "fondo"
                    for (clase in 1 until numClases) {
                        if (probabilidades[clase] > mejorProbabilidad &&
                            etiquetas[clase] != "N/A"
                        ) {
                            mejorProbabilidad = probabilidades[clase]
                            mejorClase = clase
                        }
                    }
                }
            }
        }

        return if (mejorProbabilidad < UMBRAL_MINIMO) {
            Prediccion("Ningún objeto reconocido", mejorProbabilidad)
        } else {
            Prediccion(etiquetas[mejorClase], mejorProbabilidad)
        }
    }

    /**
     * Convierte un Bitmap en el formato que espera el modelo:
     * 1. Se escala a 320x320.
     * 2. Cada canal (0..255) se pasa al rango [-1, 1], la normalización con la que se entrenó
     *    (media 0,5 y desviación 0,5 sobre valores 0..1).
     * 3. CAMBIO 6: se escribe en formato NCHW ("planos"): primero el plano rojo entero, después
     *    el verde y después el azul. El modelo anterior usaba NHWC (R, G, B de cada píxel
     *    seguidos). Si se mezclan los formatos, no da error, pero detecta cualquier cosa.
     */
    private fun preprocesar(bitmap: Bitmap): ByteBuffer {
        val escalado = bitmap.scale(anchoEntrada, altoEntrada)
        val pixeles = IntArray(anchoEntrada * altoEntrada)
        escalado.getPixels(pixeles, 0, anchoEntrada, 0, 0, anchoEntrada, altoEntrada)

        val buffer = ByteBuffer.allocateDirect(4 * 3 * pixeles.size)
            .order(ByteOrder.nativeOrder())
        // Desplazamiento (bits) de cada canal dentro del Int ARGB: rojo 16, verde 8, azul 0
        for (desplazamiento in intArrayOf(16, 8, 0)) {
            for (pixel in pixeles) {
                val canal = (pixel shr desplazamiento) and 0xFF
                buffer.putFloat(canal / MITAD_CANAL - 1f)
            }
        }
        buffer.rewind()
        return buffer
    }

    @Synchronized
    override fun close() {
        interpreter.close()
    }

    companion object {
        // Dividir entre 127,5 y restar 1 pasa el rango 0..255 a -1..1
        private const val MITAD_CANAL = 127.5f

        // Por debajo de esta probabilidad consideramos que no hay ningún objeto claro
        private const val UMBRAL_MINIMO = 0.3f

        /** softmax: p(i) = e^(logit(i) - max) / Σ e^(logit(j) - max). Restar el máximo evita desbordamientos. */
        private fun softmax(logits: FloatArray): FloatArray {
            val maximo = logits.max()
            val exps = FloatArray(logits.size) { exp(logits[it] - maximo) }
            val suma = exps.sum()
            return FloatArray(exps.size) { exps[it] / suma }
        }

        /** Carga el modelo mapeando el fichero en memoria, sin copiarlo entero. */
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

        // CAMBIO 7: lee las etiquetas de res/raw/coco_labels.txt
        private fun cargarEtiquetas(context: Context): List<String> =
            context.resources.openRawResource(R.raw.coco_labels)
                .bufferedReader()
                .useLines { lineas -> lineas.toList() }
    }
}
