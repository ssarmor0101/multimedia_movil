package es.alan_turing.linkfp

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Clase principal de la aplicación anotada con [HiltAndroidApp].
 * Sirve como el punto de inicio para la generación de código de Hilt y el contenedor de dependencias
 * de nivel de aplicación (SingletonComponent).
 */
@HiltAndroidApp
class LinkFPApplication : Application()
