package es.alan_turing.linkfp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import es.alan_turing.linkfp.R
import es.alan_turing.linkfp.model.tareas.MiTarea
import es.alan_turing.linkfp.viewmodel.TareasViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * ==============================================================================================
 * PANTALLA DE GESTIÓN DE TAREAS (Room SQLite): Tareas
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTA PANTALLA?:
 *    Muestra la lista de tareas almacenadas localmente en SQLite a través de la librería Room.
 *    Permite crear, marcar/desmarcar como completadas y eliminar tareas individualmente con animaciones.
 *
 * 2. CÓMO FUNCIONA CON HILT, ROOM Y ANIMACIONES:
 *    - Inyecta [TareasViewModel] mediante `hiltViewModel()`.
 *    - Recoge el `StateFlow` de tareas de la base de datos usando `collectAsState()`.
 *    - Utiliza `key = { it.id }` en `LazyColumn` para identificar de forma unívoca cada tarjeta.
 *    - Aplica [AnimatedVisibility] con retardo mediante corrutinas para evitar la interrupción de la animación al borrar.
 * ==============================================================================================
 *
 * @param navController Controlador de navegación para retroceder entre pantallas.
 * @param modifier Modificador de diseño.
 * @param tareasViewModel Instancia del ViewModel de tareas inyectada por Hilt.
 */
@Composable
fun Tareas(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    tareasViewModel: TareasViewModel = hiltViewModel()
) {
    val listaTareas by tareasViewModel.listaTareas.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { tareasViewModel.abrirDialogo() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.anadir_tarea)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Header con botón volver y título de la pantalla
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.volver),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.TaskAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.tareas_titulo),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (listaTareas.isEmpty()) {
                // Estado vacío cuando no existen tareas registradas
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.sin_tareas),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                // Lista reactiva de tareas registradas en Room con identificadores 'key' unívocos
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = listaTareas,
                        key = { it.id }
                    ) { tarea ->
                        ElementoTarea(
                            tarea = tarea,
                            onToggleCompletada = { tareasViewModel.cambiarEstadoTarea(tarea) },
                            onEliminar = { tareasViewModel.eliminarTarea(tarea) }
                        )
                    }
                }
            }
        }
    }

    // Diálogo emergente para añadir una nueva tarea
    if (tareasViewModel.mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { tareasViewModel.cerrarDialogo() },
            title = {
                Text(
                    text = stringResource(R.string.nueva_tarea),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = tareasViewModel.tituloInput,
                        onValueChange = { tareasViewModel.onTituloChange(it) },
                        label = { Text(stringResource(R.string.titulo_tarea)) },
                        isError = tareasViewModel.errorTitulo,
                        supportingText = if (tareasViewModel.errorTitulo) {
                            { Text(stringResource(R.string.campo_titulo_requerido)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tareasViewModel.descripcionInput,
                        onValueChange = { tareasViewModel.onDescripcionChange(it) },
                        label = { Text(stringResource(R.string.descripcion_tarea)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { tareasViewModel.agregarTarea() }) {
                    Text(stringResource(R.string.guardar_tarea))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { tareasViewModel.cerrarDialogo() }) {
                    Text(stringResource(R.string.cancelar))
                }
            }
        )
    }
}

/**
 * Componible que dibuja cada tarjeta de tarea en la lista.
 *
 * Incluye un [Checkbox] para marcar/desmarcar la tarea, tachado de texto en tareas completadas,
 * un botón con el icono de papelera alineado a la derecha para eliminar la tarea,
 * y una animación de salida ([AnimatedVisibility] con [shrinkVertically] y [fadeOut]) ejecutada
 * en una corrutina independiente con un retardo para evitar cortes en la transición.
 *
 * @param tarea Objeto [MiTarea] con los datos a renderizar.
 * @param onToggleCompletada Callback ejecutado al alternar el estado de completada (Checkbox o click en texto).
 * @param onEliminar Callback ejecutado tras finalizar la animación para borrar la tarea de Room.
 * @param modifier Modificador de diseño.
 */
@Composable
private fun ElementoTarea(
    tarea: MiTarea,
    onToggleCompletada: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var estaEliminandose by remember(tarea.id) { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val containerColor by animateColorAsState(
        targetValue = if (tarea.completada) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "containerColor"
    )

    AnimatedVisibility(
        visible = !estaEliminandose,
        exit = shrinkVertically(animationSpec = tween(durationMillis = 400)) +
                fadeOut(animationSpec = tween(durationMillis = 400))
    ) {
        ElevatedCard(
            modifier = modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleCompletada),
            colors = CardDefaults.elevatedCardColors(
                containerColor = containerColor
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Checkbox para marcar o desmarcar la tarea
                Checkbox(
                    checked = tarea.completada,
                    onCheckedChange = { onToggleCompletada() }
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Columna con el título y la descripción (hace toggle al pulsar sobre el texto)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleCompletada)
                ) {
                    Text(
                        text = tarea.titulo,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (tarea.completada) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (tarea.completada) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                    )
                    if (tarea.descripcion.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tarea.descripcion,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = if (tarea.completada) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }

                // Icono alineado a la derecha para borrado individual con animación
                IconButton(
                    onClick = {
                        if (!estaEliminandose) {
                            estaEliminandose = true
                            coroutineScope.launch {
                                delay(400.milliseconds)
                                onEliminar()
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.eliminar_tarea),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
