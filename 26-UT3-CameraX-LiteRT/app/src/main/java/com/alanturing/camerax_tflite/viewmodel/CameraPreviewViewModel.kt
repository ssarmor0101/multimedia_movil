package com.alanturing.camerax_tflite.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.util.Size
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
 * Estados posibles del panel de resultados.
 *
 * Una "sealed interface" (interfaz sellada) solo puede tener las implementaciones declaradas
 * en este mismo fichero. Así, al usar `when` sobre un EstadoClasificacion, el compilador sabe
 * que solo hay tres casos y nos avisa si nos olvidamos de alguno.
 */
sealed interface EstadoClasificacion {
    // `data object`: un único objeto (no lleva datos) con un toString() legible
    data object Analizando : EstadoClasificacion
    data class Resultado(val prediccion: Prediccion) : EstadoClasificacion
    data object Error : EstadoClasificacion
}

/**
 * ViewModel que hace de enlace entre la interfaz (Compose), la cámara (CameraX) y el modelo
 * de clasificación (LiteRT).
 *
 * Un ViewModel sobrevive a los cambios de configuración (por ejemplo, al girar el móvil la
 * Activity se destruye y se vuelve a crear, pero el ViewModel y sus datos se conservan).
 *
 * Hereda de AndroidViewModel, en lugar de ViewModel, porque necesita un Context para abrir
 * la cámara y cargar el modelo. AndroidViewModel recibe el objeto Application, cuyo contexto
 * vive tanto como la app. Nunca hay que guardar en un ViewModel el contexto de una Activity:
 * como el ViewModel vive más que ella, impediría liberar su memoria (fuga de memoria).
 */
class CameraPreviewViewModel(application: Application) : AndroidViewModel(application) {

    // PATRÓN "BACKING PROPERTY": la versión privada y modificable (_surfaceRequest) solo la
    // cambia el ViewModel; al exterior se expone una versión de solo lectura (StateFlow).
    // Un StateFlow es un flujo de datos que siempre tiene un valor actual y avisa a quien lo
    // observe (la interfaz) cada vez que cambia.

    // Petición de superficie: es donde la cámara "pinta" la imagen de previsualización
    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    // Estado del panel de resultados (null mientras no se haya tocado la pantalla)
    private val _resultado = MutableStateFlow<EstadoClasificacion?>(null)
    val resultado: StateFlow<EstadoClasificacion?> = _resultado.asStateFlow()

    private var surfaceMeteringPointFactory: SurfaceOrientedMeteringPointFactory? = null
    private var cameraControl: CameraControl? = null
    // Resolución de la previsualización, necesaria para convertir las coordenadas del toque
    private var resolucionPrevisualizacion: Size? = null

    // El modelo ocupa unos 50 MB y tarda en cargarse, así que lo creamos de forma perezosa
    // (lazy): no se carga hasta que se usa por primera vez. `lazy` es además seguro frente a
    // varios hilos. Guardamos el objeto Lazy aparte para poder saber en onCleared() si llegó
    // a crearse (y por tanto hay que cerrarlo).
    private val interpreteLazy = lazy { ModelInterpreter(application) }
    private val modelInterpreter by interpreteLazy

    // Previsualización y captura usan la misma relación de aspecto (4:3, la habitual de los
    // sensores). Así ambas imágenes muestran el mismo encuadre y un punto tocado en la
    // previsualización se corresponde con el mismo punto de la foto capturada.
    private val selectorResolucion = ResolutionSelector.Builder()
        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
        .build()

    // CASO DE USO "Preview": proporciona la imagen de previsualización
    private val cameraPreviewUseCase = Preview.Builder()
        .setResolutionSelector(selectorResolucion)
        .build()
        .apply {
            // CameraX llama a esta lambda cuando necesita una superficie donde dibujar
            setSurfaceProvider { newSurfaceRequest ->
                _surfaceRequest.value = newSurfaceRequest
                resolucionPrevisualizacion = newSurfaceRequest.resolution
                // Convierte coordenadas de la superficie en "puntos de medición" para el enfoque
                surfaceMeteringPointFactory = SurfaceOrientedMeteringPointFactory(
                    newSurfaceRequest.resolution.width.toFloat(),
                    newSurfaceRequest.resolution.height.toFloat(),
                )
            }
        }

    // CASO DE USO "ImageCapture": permite tomar fotografías
    private val imageCapture = ImageCapture.Builder()
        .setResolutionSelector(selectorResolucion)
        // Prioriza la rapidez de la captura frente a la máxima calidad
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()

    /**
     * Enlaza la cámara trasera con los casos de uso (previsualización y captura) y con el
     * ciclo de vida de la interfaz: CameraX abre y cierra la cámara automáticamente cuando la
     * pantalla se muestra u oculta.
     *
     * Es una función `suspend` que no termina nunca por sí sola: se queda esperando
     * ([awaitCancellation]) hasta que la corrutina que la llamó se cancela (cuando el
     * composable sale de la pantalla). Entonces se ejecuta el bloque `finally` y se libera
     * la cámara.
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

    // Enfoca la cámara en el punto tocado (coordenadas de la superficie de la cámara)
    fun tapToFocus(tapCoords: Offset) {
        val point = surfaceMeteringPointFactory?.createPoint(tapCoords.x, tapCoords.y) ?: return
        val meteringAction = FocusMeteringAction.Builder(point).build()
        cameraControl?.startFocusAndMetering(meteringAction)
    }

    /**
     * Toma una foto, recorta un cuadrado alrededor del punto tocado y lo clasifica.
     *
     * @param tapCoords punto tocado, en coordenadas de la superficie de previsualización.
     */
    fun captureAndClassifyImage(tapCoords: Offset) {
        // Si ya hay una clasificación en marcha, ignoramos el toque
        if (_resultado.value == EstadoClasificacion.Analizando) return
        val resolucion = resolucionPrevisualizacion ?: return

        // Pasamos el punto a coordenadas relativas (0..1) para poder aplicarlo a la foto,
        // que tiene una resolución distinta a la de la previsualización
        val xRelativa = tapCoords.x / resolucion.width
        val yRelativa = tapCoords.y / resolucion.height

        _resultado.value = EstadoClasificacion.Analizando

        // viewModelScope: ámbito de corrutinas ligado al ViewModel; si el ViewModel se destruye,
        // las corrutinas lanzadas aquí se cancelan automáticamente
        viewModelScope.launch {
            _resultado.value = try {
                // takePicture() es una función suspend: la corrutina "espera" a la foto sin
                // bloquear el hilo principal. Devuelve la imagen en memoria (ImageProxy),
                // así que no es necesario guardarla en un fichero.
                val imagen = imageCapture.takePicture()

                // withContext(Dispatchers.Default) ejecuta el bloque en un hilo secundario
                // pensado para cálculos intensivos: decodificar, recortar y clasificar la imagen
                // en el hilo principal congelaría la interfaz.
                val prediccion = withContext(Dispatchers.Default) {
                    // `use` cierra el ImageProxy al terminar. Es obligatorio cerrarlo: CameraX
                    // tiene un número limitado de búferes y no podría capturar más imágenes.
                    val recorte = imagen.use {
                        recortarYEnderezar(
                            bitmap = it.toBitmap(),
                            rotacion = it.imageInfo.rotationDegrees,
                            xRelativa = xRelativa,
                            yRelativa = yRelativa,
                        )
                    }
                    modelInterpreter.clasificar(recorte)
                }
                EstadoClasificacion.Resultado(prediccion)
            } catch (e: CancellationException) {
                // La cancelación de una corrutina se comunica mediante esta excepción.
                // Hay que relanzarla siempre para que la cancelación funcione correctamente.
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error al capturar o clasificar la imagen", e)
                EstadoClasificacion.Error
            }
        }
    }

    /**
     * Recorta un cuadrado de la foto alrededor del punto tocado y lo gira para que quede
     * "derecho".
     *
     * El sensor de la cámara suele estar montado en horizontal: la foto llega sin girar
     * y [rotacion] indica cuántos grados hay que girarla para que se vea como en pantalla.
     * La superficie de previsualización tiene esa misma orientación "de sensor", por lo que
     * las coordenadas relativas del toque se pueden aplicar directamente sobre la foto sin
     * girar; después giramos solo el recorte.
     */
    private fun recortarYEnderezar(
        bitmap: Bitmap,
        rotacion: Int,
        xRelativa: Float,
        yRelativa: Float,
    ): Bitmap {
        val recorte = calcularRecorteCuadrado(bitmap.width, bitmap.height, xRelativa, yRelativa)
        // Una Matrix describe transformaciones geométricas (giros, escalados, traslaciones)
        val matriz = Matrix().apply { postRotate(rotacion.toFloat()) }
        return Bitmap.createBitmap(
            bitmap, recorte.izquierda, recorte.arriba, recorte.lado, recorte.lado, matriz, true,
        )
    }

    // Se llama cuando el ViewModel se destruye definitivamente (al cerrar la pantalla, no al
    // girar el móvil). Es el lugar para liberar recursos como la memoria nativa del modelo.
    // (No se llama a super.onCleared() porque la implementación de la clase padre está vacía.)
    override fun onCleared() {
        if (interpreteLazy.isInitialized()) {
            modelInterpreter.close()
        }
    }

    companion object {
        private const val TAG = "CameraPreviewViewModel"
    }
}
