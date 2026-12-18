package com.alanturing.camerax_tflite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alanturing.camerax_tflite.R
import com.alanturing.camerax_tflite.viewmodel.CameraPreviewViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

/**
 * Pantalla principal. Comprueba si tenemos permiso para usar la cámara:
 * - Si lo tenemos, muestra la cámara ([CameraPreviewContent]).
 * - Si no, explica por qué lo necesitamos y ofrece un botón para pedirlo.
 *
 * Desde Android 6 los permisos "peligrosos" (cámara, micrófono, ubicación...) no basta con
 * declararlos en el AndroidManifest.xml: además hay que pedírselos al usuario mientras usa la app.
 */
// @OptIn: la API de permisos de Accompanist está marcada como experimental (podría cambiar en
// futuras versiones) y el compilador exige que aceptemos usarla de forma explícita.
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraPreviewScreen(
    viewModel: CameraPreviewViewModel,
    modifier: Modifier = Modifier
) {
    // Estado del permiso. Al ser un "estado" de Compose, cuando el usuario concede el permiso
    // la pantalla se recompone sola y pasa a mostrar la cámara.
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    if (cameraPermissionState.status.isGranted) {
        CameraPreviewContent(viewModel, modifier)
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(color = Color.Black)
                .padding(horizontal = 25.dp),
            // Separa los elementos 32 dp entre sí y los centra verticalmente
            verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val textToShow = if (cameraPermissionState.status.shouldShowRationale) {
                // El usuario ya denegó el permiso una vez: hay que explicarle por qué lo necesitamos
                stringResource(R.string.permiso_explicacion)
            } else {
                // Primera vez que se usa la app (o el usuario marcó "no volver a preguntar")
                stringResource(R.string.permiso_bienvenida)
            }
            Text(
                text = textToShow,
                color = Color.White,
                style = TextStyle(fontSize = 18.sp),
                textAlign = TextAlign.Center
            )
            // Muestra el diálogo del sistema que pide el permiso
            Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                Text(stringResource(R.string.permiso_boton))
            }
        }
    }
}
