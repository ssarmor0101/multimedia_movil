package es.alan_turing.linkfp.ui.navigationdrawer

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import es.alan_turing.linkfp.R
import es.alan_turing.linkfp.model.RutasNavegacion
import es.alan_turing.linkfp.ui.NavegacionApp
import es.alan_turing.linkfp.viewmodel.AuthViewModel
import es.alan_turing.linkfp.viewmodel.TareasViewModel
import kotlinx.coroutines.launch

/**
 * Elemento de datos que representa un ítem dentro del cajón lateral de navegación.
 */
private data class ElementoCajon(
    val titulo: String,
    val ruta: String,
    val icono: ImageVector
)

/**
 * ==============================================================================================
 * COMPONENTE CAJÓN DE NAVEGACIÓN (NavigationDrawer)
 * ==============================================================================================
 *
 * 1. ¿QUÉ HACE ESTE COMPONENTE?:
 *    Implementa un panel lateral desplegable ([ModalNavigationDrawer]) con Material 3 para
 *    la navegación global entre todas las pantallas de la aplicación.
 *
 * 2. CÓMO FUNCIONA CON JETPACK COMPOSE Y MATERIAL 3:
 *    - Utiliza `rememberDrawerState` para controlar el estado de apertura/cierre del panel lateral.
 *    - `rememberCoroutineScope` para ejecutar de forma asíncrona `drawerState.open()` y `drawerState.close()`.
 *    - `NavigationDrawerItem` renderiza cada opción resaltando la pantalla activa de acuerdo a
 *      `currentBackStackEntryAsState()`.
 *    - Permite salir de la aplicación mediante un elemento dedicado y un [AlertDialog] de confirmación.
 * ==============================================================================================
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationDrawer(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = hiltViewModel(),
    tareasViewModel: TareasViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Estado para mostrar/ocultar el diálogo de salir de la aplicación
    var showExitDialog by remember { mutableStateOf(false) }

    // Estado del usuario autenticado actual con Firebase
    val currentUser by authViewModel.currentUser.collectAsState()

    // Conteo en tiempo real de las tareas NO completadas (pendientes)
    val tareasPendientesCount by tareasViewModel.tareasPendientesCount.collectAsState()

    // Obtención del estado de la pila de navegación para identificar la ruta activa
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Lista de elementos del menú lateral
    val elementosCajon = listOf(
        ElementoCajon(
            titulo = stringResource(R.string.menu_principal),
            ruta = RutasNavegacion.Principal.route,
            icono = Icons.Default.Home
        ),
        ElementoCajon(
            titulo = stringResource(R.string.tareas),
            ruta = RutasNavegacion.Tareas.route,
            icono = Icons.Default.TaskAlt
        ),
        ElementoCajon(
            titulo = stringResource(R.string.pokedex),
            ruta = RutasNavegacion.Pokedex.route,
            icono = Icons.Default.CatchingPokemon
        ),
        ElementoCajon(
            titulo = stringResource(R.string.configuracion),
            ruta = RutasNavegacion.Configuracion.route,
            icono = Icons.Default.Settings
        ),
        ElementoCajon(
            titulo = stringResource(R.string.acerca_de),
            ruta = RutasNavegacion.AcercaDe.route,
            icono = Icons.Default.Info
        ),
        ElementoCajon(
            titulo = stringResource(R.string.ayuda),
            ruta = RutasNavegacion.Ayuda.route,
            icono = Icons.AutoMirrored.Filled.Help
        ),
        ElementoCajon(
            titulo = stringResource(R.string.historia),
            ruta = RutasNavegacion.Historia.route,
            icono = Icons.Default.History
        ),
        ElementoCajon(
            titulo = stringResource(R.string.sobre_nosotros),
            ruta = RutasNavegacion.SobreNosotros.route,
            icono = Icons.Default.Group
        ),
        ElementoCajon(
            titulo = stringResource(R.string.inicio_sesion),
            ruta = RutasNavegacion.InicioSesion.route,
            icono = Icons.Default.Person
        )
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(300.dp)
                ) {
                    // ENCABEZADO PERSONALIZADO DEL CAJÓN LATERAL
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(24.dp)
                    ) {
                        Column {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.cajon_encabezado),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentUser?.email ?: stringResource(R.string.sesion_no_iniciada),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    HorizontalDivider()

                    // LISTA DE OPCIONES NAVEGABLES DEL CAJÓN
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        elementosCajon.forEach { item ->
                            val seleccionado = currentRoute == item.ruta
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = item.titulo,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icono,
                                        contentDescription = item.titulo
                                    )
                                },
                                badge = if (item.ruta == RutasNavegacion.Tareas.route && tareasPendientesCount > 0) {
                                    @Composable {
                                        val descripcionInsignia = stringResource(
                                            R.string.insignia_tareas_pendientes,
                                            tareasPendientesCount
                                        )
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.semantics {
                                                contentDescription = descripcionInsignia
                                            }
                                        ) {
                                            Text(
                                                text = tareasPendientesCount.toString(),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                } else null,
                                selected = seleccionado,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    if (currentRoute != item.ruta) {
                                        navController.navigate(item.ruta) {
                                            popUpTo(RutasNavegacion.Principal.route) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        // Opción: Salir de la aplicación
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = stringResource(R.string.salir_aplicacion),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = stringResource(R.string.salir_aplicacion)
                                )
                            },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showExitDialog = true
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onErrorContainer,
                                unselectedTextColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    ) {
        // PANTALLA PRINCIPAL CON BARRA SUPERIOR Y CONTENEDOR DE NAVEGACIÓN
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.cajon_navegacion)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        ) { innerPadding ->
            NavegacionApp(
                modifier = Modifier.padding(innerPadding),
                navController = navController,
                authViewModel = authViewModel,
                tareasViewModel = tareasViewModel
            )
        }
    }

    // Diálogo de confirmación para salir de la aplicación
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.dialog_salir_titulo),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.dialog_salir_mensaje))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        (context as? Activity)?.finish()
                    }
                ) {
                    Text(text = stringResource(R.string.confirmar))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showExitDialog = false }
                ) {
                    Text(text = stringResource(R.string.cancelar))
                }
            }
        )
    }
}
