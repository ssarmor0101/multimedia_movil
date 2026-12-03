package es.alan_turing.linkfp.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.alan_turing.linkfp.model.ConfiguracionDataStore
import javax.inject.Singleton

/**
 * ==============================================================================================
 * MÓDULO DE INYECCIÓN DE DEPENDENCIAS GLOBAL (AppModule)
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTE MÓDULO?:
 *    [AppModule] es un módulo de Dagger Hilt encargado de proveer las dependencias de ámbito global
 *    (Singleton) para toda la aplicación, como la persistencia con [ConfiguracionDataStore] y
 *    el servicio de autenticación [FirebaseAuth].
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
     *
     * @param context Contexto global de la aplicación ([ApplicationContext]).
     * @return Instancia singleton de [ConfiguracionDataStore].
     */
    @Provides
    @Singleton
    fun provideConfiguracionDataStore(
        @ApplicationContext context: Context
    ): ConfiguracionDataStore = ConfiguracionDataStore(context)

    /**
     * Provee la instancia singleton de [FirebaseAuth] para la gestión de autenticación.
     *
     * @return Instancia activa de [FirebaseAuth].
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
}
