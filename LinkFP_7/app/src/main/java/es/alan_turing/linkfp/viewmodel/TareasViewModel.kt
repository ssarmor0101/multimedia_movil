package es.alan_turing.linkfp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.alan_turing.linkfp.model.tareas.MiTarea
import es.alan_turing.linkfp.model.tareas.RepositorioMisTareas
import kotlinx.coroutines.delay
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
 *    - Ofrece un flujo reactivo `tareasPendientesCount` con el número de tareas NO completadas.
 * ==============================================================================================
 *
 * @property repositorio Instancia inyectada por Hilt para la gestión de datos de tareas.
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

    /** Flujo reactivo de enteros que emite la cantidad de tareas NO completadas (pendientes) */
    val tareasPendientesCount: StateFlow<Int> = repositorio
        .obtenerCantidadNoCompletadasStream()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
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

    /**
     * Actualiza el valor del título ingresado en el formulario.
     *
     * @param nuevoTitulo Nuevo texto de título.
     */
    fun onTituloChange(nuevoTitulo: String) {
        tituloInput = nuevoTitulo
        if (nuevoTitulo.isNotBlank()) errorTitulo = false
    }

    /**
     * Actualiza el valor de la descripción ingresada en el formulario.
     *
     * @param nuevaDescripcion Nuevo texto de descripción.
     */
    fun onDescripcionChange(nuevaDescripcion: String) {
        descripcionInput = nuevaDescripcion
    }

    /**
     * Abre el diálogo para añadir una nueva tarea reseteando los datos del formulario.
     */
    fun abrirDialogo() {
        tituloInput = ""
        descripcionInput = ""
        errorTitulo = false
        mostrarDialogo = true
    }

    /**
     * Cierra el diálogo de nueva tarea.
     */
    fun cerrarDialogo() {
        mostrarDialogo = false
        errorTitulo = false
    }

    /**
     * Inserta una nueva tarea en la base de datos Room de forma asíncrona.
     */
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

    /**
     * Modifica una tarea alternando su estado entre completada y pendiente en la base de datos.
     *
     * @param tarea Instancia de [MiTarea] a modificar.
     */
    fun cambiarEstadoTarea(tarea: MiTarea) {
        viewModelScope.launch {
            repositorio.actualizarTarea(tarea.copy(completada = !tarea.completada))
        }
    }

    /**
     * Elimina de forma inmediata una tarea concreta de la base de datos.
     *
     * @param tarea Instancia de [MiTarea] a eliminar.
     */
    fun eliminarTarea(tarea: MiTarea) {
        viewModelScope.launch {
            repositorio.eliminarTarea(tarea)
        }
    }

    /**
     * Elimina una tarea tras un tiempo de retardo en otra corrutina para permitir
     * que la animación de salida en Compose se complete antes de alterar la BBDD.
     *
     * @param tarea Instancia de [MiTarea] a borrar.
     * @param retardoMs Tiempo de retardo en milisegundos (por defecto 400ms).
     */
    fun eliminarTareaConRetraso(tarea: MiTarea, retardoMs: Long = 400L) {
        viewModelScope.launch {
            delay(retardoMs)
            repositorio.eliminarTarea(tarea)
        }
    }
}
