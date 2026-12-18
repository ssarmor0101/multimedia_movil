package com.alanturing.camerax_tflite.ui

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.takeOrElse
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alanturing.camerax_tflite.R
import com.alanturing.camerax_tflite.viewmodel.CameraPreviewViewModel
import com.alanturing.camerax_tflite.viewmodel.EstadoClasificacion
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

// Tamaño del círculo que indica dónde se ha enfocado
private val TAMANO_INDICADOR_FOCO = 48.dp

/**
 * Muestra la imagen de la cámara. Al tocar la pantalla se enfoca ese punto, se toma una foto
 * y se muestra en la parte inferior qué objeto ha reconocido el modelo.
 */
@Composable
fun CameraPreviewContent(
    viewModel: CameraPreviewViewModel,
    modifier: Modifier = Modifier,
    // LifecycleOwner: objeto con ciclo de vida (aquí, la Activity). CameraX lo usa para
    // abrir la cámara cuando la app está visible y cerrarla cuando pasa a segundo plano.
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
) {
    // collectAsStateWithLifecycle() convierte un StateFlow del ViewModel en un estado de Compose:
    // cada vez que el ViewModel emite un valor nuevo, este composable se vuelve a dibujar
    // (se "recompone"). Además deja de escuchar cuando la app pasa a segundo plano.
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val estado by viewModel.resultado.collectAsStateWithLifecycle()

    // LaunchedEffect lanza una corrutina ligada a este composable: empieza cuando el composable
    // aparece en pantalla y se cancela cuando desaparece (o si cambia lifecycleOwner).
    // Al cancelarse, bindToCamera() libera la cámara.
    LaunchedEffect(lifecycleOwner) {
        viewModel.bindToCamera(lifecycleOwner)
    }

    // INDICADOR DE ENFOQUE
    // Cada toque genera una "petición": un par (identificador único, coordenadas).
    // `remember` conserva el valor entre recomposiciones y `mutableStateOf` hace que, al
    // cambiarlo, se redibuje la interfaz. `by` (delegación) permite leerlo y escribirlo como
    // una variable normal en lugar de usar .value.
    var autofocusRequest by remember { mutableStateOf(UUID.randomUUID() to Offset.Unspecified) }
    val autofocusRequestId = autofocusRequest.first
    // Guardamos las coordenadas de cada petición. Al ocultar el indicador las coordenadas pasan
    // a "sin especificar", pero gracias a esto el círculo no salta de sitio mientras se
    // desvanece con la animación.
    val autofocusCoords = remember(autofocusRequestId) { autofocusRequest.second }
    // Solo se muestra el indicador cuando hay unas coordenadas especificadas
    val showAutofocusIndicator = autofocusRequest.second.isSpecified

    // Oculta el indicador un segundo después de cada toque. Como la clave es el identificador,
    // un toque nuevo cancela la espera anterior y empieza a contar de nuevo.
    if (showAutofocusIndicator) {
        LaunchedEffect(autofocusRequestId) {
            delay(1.seconds)
            autofocusRequest = autofocusRequestId to Offset.Unspecified
        }
    }

    // Box apila sus hijos uno encima de otro: la cámara al fondo y, sobre ella, el indicador de
    // enfoque y el panel de resultados. El `modifier` recibido del padre se aplica solo aquí,
    // al elemento raíz (aplicarlo a varios hijos duplicaría, por ejemplo, el padding).
    Box(modifier = modifier.fillMaxSize()) {

        // La previsualización solo se puede mostrar cuando CameraX ha creado la petición de superficie
        surfaceRequest?.let { request ->
            // Convierte coordenadas de la pantalla (píxeles del composable) a coordenadas de la
            // superficie de la cámara, que tiene otra resolución, otra orientación y puede estar
            // recortada para llenar la pantalla
            val coordinateTransformer = remember { MutableCoordinateTransformer() }
            CameraXViewfinder(
                surfaceRequest = request,
                coordinateTransformer = coordinateTransformer,
                modifier = Modifier
                    .fillMaxSize()
                    // pointerInput permite detectar gestos (toques, arrastres...) en un elemento
                    .pointerInput(viewModel, coordinateTransformer) {
                        detectTapGestures { tapCoords ->
                            // `with(objeto) { ... }` permite usar dentro del bloque las funciones
                            // de extensión que define ese objeto, como transform()
                            val coordsCamara = with(coordinateTransformer) { tapCoords.transform() }
                            viewModel.tapToFocus(coordsCamara)
                            viewModel.captureAndClassifyImage(coordsCamara)
                            // El indicador se dibuja en coordenadas de pantalla
                            autofocusRequest = UUID.randomUUID() to tapCoords
                        }
                    },
            )
        }

        // Indicador animado de enfoque: aparece y desaparece con un fundido
        AnimatedVisibility(
            visible = showAutofocusIndicator,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Spacer(
                Modifier
                    .requiredSize(TAMANO_INDICADOR_FOCO)
                    // Desplaza el círculo hasta el punto tocado...
                    .offset { autofocusCoords.takeOrElse { Offset.Zero }.round() }
                    // ...y lo mueve medio tamaño hacia la izquierda y hacia arriba para que
                    // quede centrado en él (offset sitúa la esquina superior izquierda)
                    .offset(-TAMANO_INDICADOR_FOCO / 2, -TAMANO_INDICADOR_FOCO / 2)
                    .border(2.dp, Color.White, CircleShape),
            )
        }

        // Panel semitransparente en la parte inferior con el resultado de la clasificación
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter) // Posicionar al fondo
                .fillMaxWidth()
                .heightIn(min = 100.dp) // Altura mínima: crece si el texto ocupa varias líneas
                .background(Color.Black.copy(alpha = 0.5f)) // Fondo negro al 50 % de opacidad
                .padding(16.dp), // Margen para el texto
        ) {
            // `when` sobre una interfaz sellada: el compilador comprueba que tratamos todos los casos
            val texto = when (val e = estado) {
                null -> stringResource(R.string.instrucciones)
                EstadoClasificacion.Analizando -> stringResource(R.string.analizando)
                EstadoClasificacion.Error -> stringResource(R.string.error_clasificacion)
                is EstadoClasificacion.Resultado -> stringResource(
                    R.string.resultado_clasificacion,
                    e.prediccion.etiqueta,
                    e.prediccion.probabilidad * 100, // De 0..1 a porcentaje
                )
            }
            Text(
                text = texto,
                color = Color.White,
                style = TextStyle(fontSize = 18.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
