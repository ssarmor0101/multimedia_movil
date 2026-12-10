package es.alan_turing.linkfp.model.tareas

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * ==============================================================================================
 * BASE DE DATOS ROOM: BaseDatosMisTareas
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA CLASE ABSTRACTA?:
 *    `BaseDatosMisTareas` sirve como el punto de acceso principal a la base de datos SQLite integrada.
 *
 * 2. CÓMO FUNCIONA CON ROOM:
 *    - La anotación `@Database` enumera todas las entidades y la versión del esquema.
 *    - Hereda de [RoomDatabase] y expone métodos abstractos para obtener las instancias del DAO.
 *    - Aplica el patrón Singleton a través de `obtenerBaseDatos` para evitar abrir múltiples conexiones.
 * ==============================================================================================
 */
@Database(entities = [MiTarea::class], version = 1, exportSchema = false)
abstract class BaseDatosMisTareas : RoomDatabase() {

    abstract fun daoMisTareas(): DaoMisTareas

    companion object {
        @Volatile
        private var INSTANCE: BaseDatosMisTareas? = null

        fun obtenerBaseDatos(context: Context): BaseDatosMisTareas {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    BaseDatosMisTareas::class.java,
                    "base_datos_tareas_linkfp",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
