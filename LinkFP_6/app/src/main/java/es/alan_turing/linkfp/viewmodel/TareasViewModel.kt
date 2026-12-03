package es.alan_turing.linkfp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.alan_turing.linkfp.model.tareas.MiTarea
import es.alan_turing.linkfp.model.tareas.RepositorioMisTareas
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ==============================================================================================
 * VIEWMODEL PARA GESTIÓN DE TAREAS: TareasViewModel
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTE VIEWMODEL?:
 *    Administra el estado de la UI y las operaciones asíncronas con la base de datos de tareas.
 *
 * 2. CÓMO SE INTEGRA CON HILT Y ROOM:
 *    - Inyecta [RepositorioMisTareas] a través de Hilt (`@Inject constructor`).
 *    - Transforma el flujo de datos de Room `Flow<List<MiTarea>>` en un `StateFlow` reactivo para Compose.
 * ==============================================================================================
 */
@HiltViewModel
class TareasViewModel @Inject constructor(
    private val repositorio: RepositorioMisTareas
) : ViewModel() {

    /** Lista reactiva de tareas proveniente de la base de datos Room */
    val listaTareas: StateFlow<List<MiTarea>> = repositorio
        .obtenerTodasLasTareasStream()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /** Estado mutable para la entrada de texto del título */
    var tituloInput by mutableStateOf("")
        private set

    /** Estado mutable para la entrada de texto de la descripción */
    var descripcionInput by mutableStateOf("")
        private set

    /** Estado de visibilidad del diálogo de adición de tarea */
    var mostrarDialogo by mutableStateOf(false)
        private set

    /** Estado de error si se intenta guardar sin título */
    var errorTitulo by mutableStateOf(false)
        private set

    fun onTituloChange(nuevoTitulo: String) {
        tituloInput = nuevoTitulo
        if (nuevoTitulo.isNotBlank()) errorTitulo = false
    }

    fun onDescripcionChange(nuevaDescripcion: String) {
        descripcionInput = nuevaDescripcion
    }

    fun abrirDialogo() {
        tituloInput = ""
        descripcionInput = ""
        errorTitulo = false
        mostrarDialogo = true
    }

    fun cerrarDialogo() {
        mostrarDialogo = false
        errorTitulo = false
    }

    fun agregarTarea() {
        if (tituloInput.isBlank()) {
            errorTitulo = true
            return
        }
        val nuevaTarea = MiTarea(
            titulo = tituloInput.trim(),
            descripcion = descripcionInput.trim()
        )
        viewModelScope.launch {
            repositorio.insertarTarea(nuevaTarea)
            cerrarDialogo()
        }
    }

    fun cambiarEstadoTarea(tarea: MiTarea) {
        viewModelScope.launch {
            repositorio.actualizarTarea(tarea.copy(completada = !tarea.completada))
        }
    }

    fun eliminarTarea(tarea: MiTarea) {
        viewModelScope.launch {
            repositorio.eliminarTarea(tarea)
        }
    }
}
