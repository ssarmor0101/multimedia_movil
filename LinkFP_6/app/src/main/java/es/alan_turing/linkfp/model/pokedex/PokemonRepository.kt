package es.alan_turing.linkfp.model.pokedex

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import es.alan_turing.linkfp.R
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ==============================================================================================
 * ¿QUÉ HACE EL PATRÓN REPOSITORIO (`PokemonRepository`) Y CÓMO GESTIONA EL FALLBACK LOCAL?
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE EL REPOSITORIO?:
 *    El patrón Repositorio actúa como un intermediario o "fuente única de la verdad" entre los orígenes
 *    de datos (red, base de datos local, archivos de recursos) y la capa de presentación (ViewModel).
 *    Aísla la lógica de obtención de datos para que el ViewModel no sepa ni le importe de dónde vienen.
 *
 * 2. CÓMO SE INTEGRA CON INYECCIÓN DE DEPENDENCIAS (Hilt):
 *    - Inyecta [ClientePokemon] y [@ApplicationContext] mediante el constructor `@Inject`.
 *    - Primero intenta consumir los datos de Internet utilizando Retrofit 2 ([ClientePokemon]).
 *    - Si la petición tiene éxito, retorna la lista de Pokémon remota.
 *    - Si la red falla, se captura la excepción y se ejecuta `cargarDesdeRawLocal()` usando el contexto inyectado.
 * ==============================================================================================
 *
 * @property clientePokemon Cliente de red inyectado o por defecto [RetrofitInstance.api].
 * @property defaultContext Contexto inyectado de la aplicación para fallback de JSON local.
 */
@Singleton
class PokemonRepository @Inject constructor(
    private val clientePokemon: ClientePokemon = RetrofitInstance.api,
    @ApplicationContext private val defaultContext: Context? = null
) {
    /**
     * Obtiene la lista de Pokémon solicitándola a la API con Retrofit 2.
     * En caso de error de red, carga y parsea el archivo local 'pokedex_simple.json'.
     *
     * @param context Contexto opcional de Android. Si es null, utiliza el contexto inyectado por Hilt.
     * @return Lista de objetos [DatosPokemon].
     */
    suspend fun getPokemons(context: Context? = null): List<DatosPokemon> {
        val targetContext = context ?: defaultContext
        return try {
            val response = clientePokemon.getPokemons()
            if (response.pokemon.isNotEmpty()) {
                response.pokemon
            } else {
                cargarDesdeRawLocal(targetContext)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            cargarDesdeRawLocal(targetContext)
        }
    }

    /**
     * Lee el recurso crudo 'res/raw/pokedex_simple.json' y lo convierte en lista de objetos con Gson.
     */
    private fun cargarDesdeRawLocal(context: Context?): List<DatosPokemon> {
        if (context == null) return emptyList()
        return try {
            val inputStream = context.resources.openRawResource(R.raw.pokedex_simple)
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<DatosPokemon>>() {}.type
            Gson().fromJson(jsonString, type) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
