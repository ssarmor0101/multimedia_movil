package com.alanturing.camerax_tflite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alanturing.camerax_tflite.ui.CameraPreviewScreen
import com.alanturing.camerax_tflite.ui.theme.CameraXTFLiteTheme
import com.alanturing.camerax_tflite.viewmodel.CameraPreviewViewModel

// Única Activity de la app (punto de entrada declarado en AndroidManifest.xml).
// ComponentActivity es la Activity base recomendada para aplicaciones hechas con Compose.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dibuja la app a pantalla completa, también detrás de las barras de estado y de
        // navegación. El Scaffold nos indica después cuánto espacio ocupan esas barras.
        enableEdgeToEdge()
        // setContent sustituye al clásico setContentView(layout XML): la interfaz se
        // define con funciones @Composable
        setContent {
            CameraXTFLiteTheme {
                // viewModel() devuelve el ViewModel de esta Activity: lo crea la primera vez y
                // devuelve la misma instancia en las siguientes (por ejemplo, tras girar el móvil)
                val viewModel: CameraPreviewViewModel = viewModel()
                // Scaffold es la estructura básica de una pantalla Material. innerPadding son los
                // márgenes necesarios para no quedar tapados por las barras del sistema.
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    CameraPreviewScreen(viewModel, Modifier.padding(innerPadding))
                }
            }
        }
    }
}
