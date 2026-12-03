package es.alan_turing.linkfp

import android.app.Application
import es.alan_turing.linkfp.model.tareas.ContenedorMisTareas
import es.alan_turing.linkfp.model.tareas.ContenedorMisTareasApp

/**
 * ==============================================================================================
 * CLASE DE APLICACIÓN BASE: AplicacionTareas
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA CLASE?:
 *    Inicializa el contenedor de dependencias manual de la aplicación ([ContenedorMisTareas]).
 *
 * 2. CÓMO FUNCIONA:
 *    - Se ejecuta en el arranque de la aplicación Android.
 *    - Inicializa `contenedor` con la instancia `ContenedorMisTareasApp`.
 * ==============================================================================================
 */
open class AplicacionTareas : Application() {
    lateinit var contenedor: ContenedorMisTareas

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorMisTareasApp(this)
    }
}
