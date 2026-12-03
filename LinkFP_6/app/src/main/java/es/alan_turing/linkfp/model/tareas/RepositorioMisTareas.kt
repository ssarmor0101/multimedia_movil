package es.alan_turing.linkfp.model.tareas

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ==============================================================================================
 * REPOSICION DE DATOS PARA MIS TAREAS: RepositorioMisTareas
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA INTERFAZ Y SU IMPLEMENTACIÓN?:
 *    Abstrae el origen de datos de las tareas para la capa de presentación (ViewModel/UI).
 *
 * 2. CÓMO FUNCIONA EL PATRÓN REPOSITORY:
 *    - Define las operaciones CRUD desconectando la lógica de negocio de la fuente concreta (Room).
 *    - `RepositorioMisTareasOffline` implementa la interfaz conectándose a [DaoMisTareas].
 * ==============================================================================================
 */
interface RepositorioMisTareas {
    fun obtenerTodasLasTareasStream(): Flow<List<MiTarea>>
    fun obtenerTareaStream(id: Int): Flow<MiTarea?>
    suspend fun insertarTarea(tarea: MiTarea)
    suspend fun actualizarTarea(tarea: MiTarea)
    suspend fun eliminarTarea(tarea: MiTarea)
}

/**
 * Implementación offline respaldada por Room DAO.
 */
@Singleton
class RepositorioMisTareasOffline @Inject constructor(
    private val daoMisTareas: DaoMisTareas
) : RepositorioMisTareas {
    override fun obtenerTodasLasTareasStream(): Flow<List<MiTarea>> = daoMisTareas.obtenerTodas()
    override fun obtenerTareaStream(id: Int): Flow<MiTarea?> = daoMisTareas.obtenerPorId(id)
    override suspend fun insertarTarea(tarea: MiTarea) = daoMisTareas.insertar(tarea)
    override suspend fun actualizarTarea(tarea: MiTarea) = daoMisTareas.actualizar(tarea)
    override suspend fun eliminarTarea(tarea: MiTarea) = daoMisTareas.eliminar(tarea)
}
