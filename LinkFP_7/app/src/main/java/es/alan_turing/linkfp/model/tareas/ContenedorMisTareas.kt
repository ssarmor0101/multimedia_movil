package es.alan_turing.linkfp.model.tareas

import android.content.Context

/**
 * ==============================================================================================
 * CONTENEDOR DE DEPENDENCIAS DE TAREAS: ContenedorMisTareas
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA INTERFAZ Y SU CLASE?:
 *    Contenedor manual de dependencias para el módulo de tareas que provee la instancia del repositorio.
 *
 * 2. CÓMO FUNCIONA:
 *    - `ContenedorMisTareasApp` inicializa la base de datos `BaseDatosMisTareas` y expone el `RepositorioMisTareas`.
 * ==============================================================================================
 */
interface ContenedorMisTareas {
    val repositorioMisTareas: RepositorioMisTareas
}

/**
 * Implementación concreta del contenedor de dependencias manual.
 */
class ContenedorMisTareasApp(private val context: Context) : ContenedorMisTareas {
    override val repositorioMisTareas: RepositorioMisTareas by lazy {
        RepositorioMisTareasOffline(
            BaseDatosMisTareas.obtenerBaseDatos(context).daoMisTareas()
        )
    }
}
