package es.alan_turing.linkfp.model.tareas

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * ==============================================================================================
 * ENTIDAD DE DATOS ROOM: MiTarea
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA CLASE?:
 *    `MiTarea` representa una entidad (tabla) en la base de datos SQLite integrada mediante Room.
 *    Cada instancia de esta clase corresponde a una fila en la tabla "mis_tareas".
 *
 * 2. CÓMO FUNCIONA ROOM CON ENTIDADES:
 *    - La anotación `@Entity(tableName = "mis_tareas")` le indica a Room que cree la tabla SQLite.
 *    - La anotación `@PrimaryKey(autoGenerate = true)` define la clave primaria de incremento automático.
 * ==============================================================================================
 *
 * @property id Identificador único de la tarea (auto-generado por Room).
 * @property titulo Título o nombre descriptivo de la tarea.
 * @property descripcion Detalles adicionales u observaciones sobre la tarea.
 * @property completada Estado de la tarea (verdadero si se ha marcado como completada).
 * @property fechaCreacion Timestamp en milisegundos del momento de creación.
 */
@Entity(tableName = "mis_tareas")
data class MiTarea(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titulo: String,
    val descripcion: String = "",
    val completada: Boolean = false,
    val fechaCreacion: Long = System.currentTimeMillis()
)
