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
    /**
     * Obtiene el flujo completo de tareas registradas.
     *
     * @return [Flow] con la lista de tareas [MiTarea].
     */
    fun obtenerTodasLasTareasStream(): Flow<List<MiTarea>>

    /**
     * Obtiene el flujo de la cantidad de tareas NO completadas (pendientes).
     *
     * @return [Flow] de enteros con el número de tareas no marcadas.
     */
    fun obtenerCantidadNoCompletadasStream(): Flow<Int>

    /**
     * Obtiene el flujo de una tarea por su ID.
     *
     * @param id Identificador de la tarea.
     * @return [Flow] con la tarea o nulo si no existe.
     */
    fun obtenerTareaStream(id: Int): Flow<MiTarea?>

    /**
     * Inserta una nueva tarea.
     *
     * @param tarea Objeto [MiTarea] a insertar.
     */
    suspend fun insertarTarea(tarea: MiTarea)

    /**
     * Actualiza el estado o datos de una tarea.
     *
     * @param tarea Objeto [MiTarea] modificado.
     */
    suspend fun actualizarTarea(tarea: MiTarea)

    /**
     * Elimina una tarea específica.
     *
     * @param tarea Objeto [MiTarea] a eliminar.
     */
    suspend fun eliminarTarea(tarea: MiTarea)
}

/**
 * Implementación offline respaldada por Room DAO.
 *
 * @property daoMisTareas DAO de acceso a datos de tareas Room.
 */
@Singleton
class RepositorioMisTareasOffline @Inject constructor(
    private val daoMisTareas: DaoMisTareas
) : RepositorioMisTareas {
    override fun obtenerTodasLasTareasStream(): Flow<List<MiTarea>> = daoMisTareas.obtenerTodas()
    override fun obtenerCantidadNoCompletadasStream(): Flow<Int> = daoMisTareas.obtenerCantidadNoCompletadas()
    override fun obtenerTareaStream(id: Int): Flow<MiTarea?> = daoMisTareas.obtenerPorId(id)
    override suspend fun insertarTarea(tarea: MiTarea) = daoMisTareas.insertar(tarea)
    override suspend fun actualizarTarea(tarea: MiTarea) = daoMisTareas.actualizar(tarea)
    override suspend fun eliminarTarea(tarea: MiTarea) = daoMisTareas.eliminar(tarea)
}
