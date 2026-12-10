package es.alan_turing.linkfp.model.tareas

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * ==============================================================================================
 * OBJETO DE ACCESO A DATOS (DAO): DaoMisTareas
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA INTERFAZ?:
 *    `DaoMisTareas` proporciona los métodos que el resto de la aplicación utiliza para interactuar
 *    con los datos de la tabla "mis_tareas".
 *
 * 2. CÓMO FUNCIONA ROOM CON DAOS:
 *    - La anotación `@Dao` indica a Room que genere la implementación de las consultas SQL.
 *    - Las funciones que devuelven `Flow` emiten automáticamente un nuevo valor cada vez que la tabla cambia.
 *    - Las funciones `suspend` ejecutan operaciones asíncronas de lectura/escritura en segundo plano.
 * ==============================================================================================
 */
@Dao
interface DaoMisTareas {

    /**
     * Obtiene el flujo constante de todas las tareas ordenadas por fecha de creación descendente.
     *
     * @return [Flow] con la lista completa de tareas.
     */
    @Query("SELECT * FROM mis_tareas ORDER BY fechaCreacion DESC")
    fun obtenerTodas(): Flow<List<MiTarea>>

    /**
     * Obtiene un flujo reactivo que emite el número total de tareas que NO están marcadas como completadas.
     *
     * @return [Flow] de enteros con la cantidad de tareas pendientes.
     */
    @Query("SELECT COUNT(*) FROM mis_tareas WHERE completada = 0")
    fun obtenerCantidadNoCompletadas(): Flow<Int>

    /**
     * Obtiene una tarea específica por su ID.
     */
    @Query("SELECT * FROM mis_tareas WHERE id = :id")
    fun obtenerPorId(id: Int): Flow<MiTarea?>

    /**
     * Inserta una nueva tarea en la base de datos.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(tarea: MiTarea)

    /**
     * Actualiza los datos de una tarea existente.
     */
    @Update
    suspend fun actualizar(tarea: MiTarea)

    /**
     * Elimina una tarea de la base de datos.
     */
    @Delete
    suspend fun eliminar(tarea: MiTarea)
}
