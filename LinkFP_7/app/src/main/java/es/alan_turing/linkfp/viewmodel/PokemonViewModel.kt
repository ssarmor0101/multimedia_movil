package es.alan_turing.linkfp.viewmodel

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import es.alan_turing.linkfp.model.pokedex.DatosPokemon
import es.alan_turing.linkfp.model.pokedex.PokemonRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ==============================================================================================
 * ¿QUÉ HACE EL VIEWMODEL (`PokemonViewModel`) Y CÓMO GESTIONA EL ESTADO DE LA UI Y HILT?
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE EL VIEWMODEL?:
 *    El ViewModel preserva y gestiona los datos relacionados con la UI de forma consciente del ciclo
 *    de vida de Android (Lifecycle-Aware). Sobrevive a rotaciones de pantalla y cambios de configuración.
 *
 * 2. CÓMO SE INTEGRA CON HILT:
 *    - Anotado con `@HiltViewModel`, permite la inyección automática del [PokemonRepository] y del [@ApplicationContext].
 *    - Expone la lista de Pokémon mediante `State<List<DatosPokemon>>` para la UI de Jetpack Compose.
 * ==============================================================================================
 *
 * @property repository Instancia del repositorio de datos [PokemonRepository] inyectada por Hilt.
 * @property appContext Contexto de la aplicación inyectado por Hilt.
 */
@HiltViewModel
class PokemonViewModel @Inject constructor(
    private val repository: PokemonRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    /** Estado mutable privado que almacena la lista de Pokémon */
    private val _listaPokemons = mutableStateOf<List<DatosPokemon>>(emptyList())

    /** Estado inmutable público observado por la UI en Compose */
    val listaPokemons: State<List<DatosPokemon>> = _listaPokemons

    /** Estado mutable de carga para controlar el indicador de progreso circular */
    private val _isLoading = mutableStateOf(true)
    val isLoading: State<Boolean> = _isLoading

    /**
     * Inicia el proceso asíncrono en segundo plano para cargar los datos desde el repositorio.
     *
     * @param context Contexto opcional de Android. Si es null, utiliza el contexto inyectado por Hilt.
     */
    fun cargarPokemons(context: Context? = null) {
        val targetContext = context ?: appContext
        viewModelScope.launch {
            _isLoading.value = true
            val resultado = repository.getPokemons(targetContext)
            _listaPokemons.value = resultado
            _isLoading.value = false
        }
    }
}
