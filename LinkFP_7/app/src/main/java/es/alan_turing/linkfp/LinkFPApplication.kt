package es.alan_turing.linkfp

import dagger.hilt.android.HiltAndroidApp

/**
 * Clase principal de la aplicación anotada con [HiltAndroidApp].
 * Hereda de [AplicacionTareas] para dar soporte al contenedor manual y al mismo tiempo servir
 * como el punto de inicio para la generación de código de Hilt y el contenedor de dependencias
 * de nivel de aplicación (SingletonComponent).
 */
@HiltAndroidApp
class LinkFPApplication : AplicacionTareas()
