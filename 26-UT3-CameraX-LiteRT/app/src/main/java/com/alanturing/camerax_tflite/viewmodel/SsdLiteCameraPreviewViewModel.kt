package com.alanturing.camerax_tflite.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.takePicture
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estados posibles del panel de resultados para detección de objetos con SSDLite.
 */
sealed interface EstadoDeteccion {
    data object Analizando : EstadoDeteccion
    data class Resultado(val detecciones: List<Deteccion>) : EstadoDeteccion
    data object Error : EstadoDeteccion
}

/**
 * ViewModel que enlaza la interfaz con la cámara (CameraX) y el modelo de detección de objetos SSDLite (LiteRT).
 *
 * Mantiene la lógica de ciclo de vida de la cámara, enfoque por toque, captura de fotos
 * y procesamiento en segundo plano mediante SsdLiteModelInterpreter sobre la imagen completa.
 */
class SsdLiteCameraPreviewViewModel(application: Application) : AndroidViewModel(application) {

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _resultado = MutableStateFlow<EstadoDeteccion?>(null)
    val resultado: StateFlow<EstadoDeteccion?> = _resultado.asStateFlow()

    private var surfaceMeteringPointFactory: SurfaceOrientedMeteringPointFactory? = null
    private var cameraControl: CameraControl? = null

    private val interpreteLazy = lazy { SsdLiteModelInterpreter(application) }
    private val modelInterpreter by interpreteLazy

    private val selectorResolucion = ResolutionSelector.Builder()
        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
        .build()

    private val cameraPreviewUseCase = Preview.Builder()
        .setResolutionSelector(selectorResolucion)
        .build()
        .apply {
            setSurfaceProvider { newSurfaceRequest ->
                _surfaceRequest.value = newSurfaceRequest
                surfaceMeteringPointFactory = SurfaceOrientedMeteringPointFactory(
                    newSurfaceRequest.resolution.width.toFloat(),
                    newSurfaceRequest.resolution.height.toFloat(),
                )
            }
        }

    private val imageCapture = ImageCapture.Builder()
        .setResolutionSelector(selectorResolucion)
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()

    /**
     * Enlaza la cámara trasera con los casos de uso y el ciclo de vida.
     */
    suspend fun bindToCamera(lifecycleOwner: LifecycleOwner) {
        val processCameraProvider = ProcessCameraProvider.awaitInstance(getApplication())
        val camera = processCameraProvider.bindToLifecycle(
            lifecycleOwner, DEFAULT_BACK_CAMERA, cameraPreviewUseCase, imageCapture,
        )
        cameraControl = camera.cameraControl

        try {
            awaitCancellation()
        } finally {
            processCameraProvider.unbindAll()
            cameraControl = null
        }
    }

    /**
     * Enfoca la cámara en el punto tocado.
     */
    fun tapToFocus(tapCoords: Offset) {
        val point = surfaceMeteringPointFactory?.createPoint(tapCoords.x, tapCoords.y) ?: return
        val meteringAction = FocusMeteringAction.Builder(point).build()
        cameraControl?.startFocusAndMetering(meteringAction)
    }

    /**
     * Toma una foto y detecta objetos en toda la imagen usando SSDLite.
     */
    fun captureAndDetectObjects(tapCoords: Offset) {
        if (_resultado.value == EstadoDeteccion.Analizando) return

        _resultado.value = EstadoDeteccion.Analizando

        viewModelScope.launch {
            _resultado.value = try {
                val imagen = imageCapture.takePicture()
                val detecciones = withContext(Dispatchers.Default) {
                    val imagenRotada = imagen.use { img ->
                        val bitmapOriginal = img.toBitmap()
                        val rotacion = img.imageInfo.rotationDegrees
                        if (rotacion != 0) {
                            val matriz = Matrix().apply { postRotate(rotacion.toFloat()) }
                            Bitmap.createBitmap(
                                bitmapOriginal,
                                0,
                                0,
                                bitmapOriginal.width,
                                bitmapOriginal.height,
                                matriz,
                                true,
                            )
                        } else {
                            bitmapOriginal
                        }
                    }
                    modelInterpreter.detectar(imagenRotada)
                }
                EstadoDeteccion.Resultado(detecciones)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error al capturar o detectar objetos con SSDLite", e)
                EstadoDeteccion.Error
            }
        }
    }

    override fun onCleared() {
        if (interpreteLazy.isInitialized()) {
            modelInterpreter.close()
        }
    }

    companion object {
        private const val TAG = "SsdLiteCameraPreviewViewModel"
    }
}
