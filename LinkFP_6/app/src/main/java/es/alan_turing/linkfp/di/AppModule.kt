package es.alan_turing.linkfp.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.alan_turing.linkfp.model.ConfiguracionDataStore
import es.alan_turing.linkfp.model.tareas.BaseDatosMisTareas
import es.alan_turing.linkfp.model.tareas.ContenedorMisTareas
import es.alan_turing.linkfp.model.tareas.ContenedorMisTareasApp
import es.alan_turing.linkfp.model.tareas.DaoMisTareas
import es.alan_turing.linkfp.model.tareas.RepositorioMisTareas
import es.alan_turing.linkfp.model.tareas.RepositorioMisTareasOffline
import javax.inject.Singleton

/**
 * ==============================================================================================
 * MÓDULO DE INYECCIÓN DE DEPENDENCIAS GLOBAL (AppModule)
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTE MÓDULO?:
 *    [AppModule] es un módulo de Dagger Hilt encargado de proveer las dependencias de ámbito global
 *    (Singleton) para toda la aplicación, como la persistencia con [ConfiguracionDataStore],
 *    el servicio de autenticación [FirebaseAuth] y la base de datos Room [BaseDatosMisTareas].
 *
 * 2. CÓMO FUNCIONA CON HILT:
 *    - La anotación `@Module` le indica a Hilt que esta clase contiene instrucciones de suministro.
 *    - `@InstallIn(SingletonComponent::class)` especifica que los componentes proporcionados
 *      permanecerán vivos durante todo el ciclo de vida de la aplicación.
 *    - `@Provides` y `@Singleton` definen las funciones creadoras garantizando instancias únicas.
 * ==============================================================================================
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * Provee la instancia única de [ConfiguracionDataStore] inyectando el contexto de la aplicación.
     */
    @Provides
    @Singleton
    fun provideConfiguracionDataStore(
        @ApplicationContext context: Context
    ): ConfiguracionDataStore = ConfiguracionDataStore(context)

    /**
     * Provee la instancia singleton de [FirebaseAuth] para la gestión de autenticación.
     */
    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            FirebaseAuth.getInstance()
        }
    }

    /**
     * Provee la instancia singleton de la base de datos Room de tareas.
     */
    @Provides
    @Singleton
    fun provideBaseDatosMisTareas(
        @ApplicationContext context: Context
    ): BaseDatosMisTareas = BaseDatosMisTareas.obtenerBaseDatos(context)

    /**
     * Provee la instancia del DAO de tareas.
     */
    @Provides
    @Singleton
    fun provideDaoMisTareas(
        database: BaseDatosMisTareas
    ): DaoMisTareas = database.daoMisTareas()

    /**
     * Provee el repositorio de tareas offline respaldado por Room.
     */
    @Provides
    @Singleton
    fun provideRepositorioMisTareas(
        dao: DaoMisTareas
    ): RepositorioMisTareas = RepositorioMisTareasOffline(dao)

    /**
     * Provee el contenedor de dependencias manual de tareas.
     */
    @Provides
    @Singleton
    fun provideContenedorMisTareas(
        @ApplicationContext context: Context
    ): ContenedorMisTareas = ContenedorMisTareasApp(context)
}
