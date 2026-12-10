package es.alan_turing.linkfp.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.alan_turing.linkfp.model.pokedex.ClientePokemon
import es.alan_turing.linkfp.model.pokedex.PokemonRepository
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

/**
 * ==============================================================================================
 * MÓDULO DE DE INYECCIÓN DE DEPENDENCIAS DE RED (NetworkModule)
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTE MÓDULO?:
 *    [NetworkModule] provee a la arquitectura las dependencias de red ([Retrofit], [ClientePokemon])
 *    y el repositorio de datos [PokemonRepository] desacoplando la instanciación directa.
 *
 * 2. CÓMO FUNCIONA CON HILT:
 *    - `@InstallIn(SingletonComponent::class)` asegura que Retrofit y el cliente API sean
 *      reutilizados en toda la app sin reconstruir el cliente HTTP en cada petición.
 *    - Inyecta `@ApplicationContext` en el repositorio para soportar la carga local de Pokédex si falla la red.
 * ==============================================================================================
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** URL base para las peticiones HTTP de la Pokédex */
    private const val BASE_URL = "https://raw.githubusercontent.com/"

    /**
     * Provee la instancia singleton de [Retrofit] configurada con la URL base y el convertidor Gson.
     *
     * @return Objeto [Retrofit] configurado.
     */
    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /**
     * Provee el cliente API de red [ClientePokemon] a partir de la instancia de [Retrofit].
     *
     * @param retrofit Instancia de Retrofit inyectada.
     * @return Objeto [ClientePokemon] para realizar peticiones HTTP GET.
     */
    @Provides
    @Singleton
    fun provideClientePokemon(retrofit: Retrofit): ClientePokemon {
        return retrofit.create(ClientePokemon::class.java)
    }

    /**
     * Provee la instancia de [PokemonRepository] inyectando el cliente API y el contexto global.
     *
     * @param clientePokemon Cliente HTTP Retrofit.
     * @param context Contexto de la aplicación para fallback de JSON local en caso de error.
     * @return Instancia singleton de [PokemonRepository].
     */
    @Provides
    @Singleton
    fun providePokemonRepository(
        clientePokemon: ClientePokemon,
        @ApplicationContext context: Context
    ): PokemonRepository {
        return PokemonRepository(clientePokemon, context)
    }
}
