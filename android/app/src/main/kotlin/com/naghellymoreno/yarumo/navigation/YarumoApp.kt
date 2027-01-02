package com.naghellymoreno.yarumo.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.feature.documentos.AgregarHoja
import com.naghellymoreno.yarumo.feature.documentos.AgregarViewModel
import com.naghellymoreno.yarumo.feature.documentos.rememberLanzadores
import com.naghellymoreno.yarumo.feature.grupo.CrearGrupoScreen
import com.naghellymoreno.yarumo.feature.grupo.GrupoViewModel
import com.naghellymoreno.yarumo.feature.pacientes.PacientesViewModel
import com.naghellymoreno.yarumo.feature.recordatorios.AbrirPendienteViewModel
import com.naghellymoreno.yarumo.ui.components.LogoYarumo
import kotlinx.coroutines.launch

/** En el primer uso pide el nombre del grupo familiar; después muestra la app. */
@Composable
fun YarumoApp(grupo: GrupoViewModel = hiltViewModel()) {
    val estado by grupo.estado.collectAsStateWithLifecycle()
    if (estado == GrupoViewModel.Estado.Listo) {
        AppConGrupo()
    } else {
        CrearGrupoScreen(estado, onNombre = grupo::cambiarNombre, onCrear = grupo::crear)
    }
}

/** Estructura general: barra superior con menú, contenido, barra inferior y botón Agregar. */
@Composable
private fun AppConGrupo(
    agregar: AgregarViewModel = hiltViewModel(),
    pacientes: PacientesViewModel = hiltViewModel(),
    abrirPendiente: AbrirPendienteViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val destino = entradaActual?.destination
    val enFormulario = destino?.hasRoute<Ruta.FormularioDocumento>() == true
    val estadoPacientes by pacientes.estado.collectAsStateWithLifecycle()
    val recibido by agregar.recibido.collectAsStateWithLifecycle()
    val porAbrir by abrirPendiente.solicitud.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    val sinApp = stringResource(R.string.agregar_sin_app)
    val guardado = stringResource(R.string.documento_guardado)
    val sinRecordatorios = stringResource(R.string.pendiente_sin_recordatorios)
    var eligiendo by remember { mutableStateOf(false) }

    fun abrirFormulario(id: DocumentoId, origen: String?, recuperado: Boolean = false) =
        navController.navigate(Ruta.FormularioDocumento(id.valor.toString(), origen, recuperado))

    val lanzadores = rememberLanzadores(
        viewModel = agregar,
        onElegido = { id, origen -> abrirFormulario(id, origen) },
        onError = { alcance.launch { avisos.showSnackbar(sinApp) } },
    )

    // Espera a que la navegación tenga su primera pantalla. Primero va el borrador que quedó sin
    // guardar, para que nunca se confunda con el archivo que se acaba de recibir.
    LaunchedEffect(destino != null, recibido) {
        if (destino == null) return@LaunchedEffect
        if (!enFormulario) agregar.buscarPendiente()?.let { abrirFormulario(it, null, recuperado = true) }
        recibido?.let {
            agregar.alAbrirRecibido()
            abrirFormulario(agregar.nuevoId(), it)
        }
    }

    // Lo que se tocó en la notificación. Espera si hay un documento sin guardar.
    LaunchedEffect(destino != null, enFormulario, porAbrir) {
        val solicitud = porAbrir
        if (destino == null || enFormulario || solicitud == null) return@LaunchedEffect
        abrirPendiente.alAbrir()
        // Sin launchSingleTop: puede estar abierto el detalle de otro pendiente.
        navController.navigate(Ruta.DetallePendiente(solicitud.id.valor.toString(), solicitud.accion.name))
    }

    Scaffold(
        topBar = {
            // En el formulario solo se sale guardando o descartando: así no se pierde el archivo.
            BarraSuperior(conMenu = !enFormulario, onDestino = { navController.irADestinoDeMenu(it.ruta) })
        },
        bottomBar = {
            // El visor usa toda la altura para el documento.
            if (!enFormulario && destino?.hasRoute<Ruta.VisorDocumento>() != true) {
                BarraInferior(
                    destinoActual = destino,
                    onDestino = { navController.irADestinoPrincipal(it.ruta) },
                )
            }
        },
        snackbarHost = { SnackbarHost(avisos) },
        floatingActionButton = {
            val conBoton = destino?.hasRoute<Ruta.InicioPaciente>() == true ||
                destino?.hasRoute<Ruta.Archivos>() == true
            if (conBoton && estadoPacientes?.elegido != null) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.agregar_boton)) },
                    icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null) },
                    onClick = { eligiendo = true },
                )
            }
        },
    ) { margenes ->
        YarumoNavHost(
            navController = navController,
            onDocumentoGuardado = { alcance.launch { avisos.showSnackbar(guardado) } },
            onSinRecordatorios = { alcance.launch { avisos.showSnackbar(sinRecordatorios) } },
            modifier = Modifier
                .padding(margenes)
                .consumeWindowInsets(margenes),
        )
    }

    if (eligiendo) AgregarHoja(lanzadores, onCerrar = { eligiendo = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraSuperior(conMenu: Boolean, onDestino: (DestinoMenu) -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        navigationIcon = { LogoYarumo(40.dp, Modifier.padding(start = 12.dp, end = 8.dp)) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        actions = {
            if (conMenu) Box {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu),
                        contentDescription = stringResource(R.string.menu_abrir),
                    )
                }
                DropdownMenu(
                    expanded = menuAbierto,
                    onDismissRequest = { menuAbierto = false },
                    // Borde en lugar de sombra, como las tarjetas.
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    DestinoMenu.entries.forEach { destino ->
                        DropdownMenuItem(
                            text = { Text(stringResource(destino.etiqueta)) },
                            onClick = {
                                menuAbierto = false
                                onDestino(destino)
                            },
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun BarraInferior(
    destinoActual: NavDestination?,
    onDestino: (DestinoPrincipal) -> Unit,
) {
    // Verde solo en el destino activo, sobre un indicador neutro.
    val colores = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
    NavigationBar {
        DestinoPrincipal.entries.forEach { destino ->
            NavigationBarItem(
                selected = destinoActual?.hasRoute(destino.ruta::class) == true,
                onClick = { onDestino(destino) },
                icon = {
                    // La etiqueta visible ya describe el botón al lector de pantalla.
                    Icon(painterResource(destino.icono), contentDescription = null)
                },
                label = {
                    Text(
                        text = stringResource(destino.etiqueta),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = colores,
            )
        }
    }
}

/** Vuelve al inicio antes de cambiar de pestaña, para no acumular pantallas. */
internal fun NavHostController.irADestinoPrincipal(ruta: Ruta) {
    navigate(ruta) {
        popUpTo(graph.findStartDestination().id)
        launchSingleTop = true
    }
}

private fun NavHostController.irADestinoDeMenu(ruta: Ruta) {
    navigate(ruta) { launchSingleTop = true }
}
