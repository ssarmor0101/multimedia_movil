package es.alan_turing.linkfp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import es.alan_turing.linkfp.ui.navigationdrawer.NavigationDrawer
import es.alan_turing.linkfp.ui.theme.LinkFPTheme

/**
 * ==============================================================================================
 * CÓMO SE INTEGRA EL CAJÓN DE NAVEGACIÓN Y HILT EN LA ACTIVIDAD PRINCIPAL (MainActivity)
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA CLASE?:
 *    `MainActivity` es el punto de entrada de la aplicación Android. Inicializa la interfaz
 *    declarativa con Jetpack Compose invocando a [NavigationDrawer].
 *
 * 2. CÓMO SE INTEGRA CON DAGGER HILT:
 *    - La anotación `@AndroidEntryPoint` le indica a Hilt que debe inyectar dependencias en esta actividad.
 *
 * 3. ¿CÓMO FUNCIONA LA INTEGRACIÓN DEL CAJÓN LATERAL DE NAVEGACIÓN?:
 *    - `enableEdgeToEdge()` habilita el diseño expansivo en toda la pantalla.
 *    - `LinkFPTheme` aplica los colores y temas de la aplicación.
 *    - Invoca a [NavigationDrawer], que envuelve toda la UI en un panel lateral desplegable.
 * ==============================================================================================
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LinkFPTheme(dynamicColor = false) {
                NavigationDrawer()
            }
        }
    }
}
