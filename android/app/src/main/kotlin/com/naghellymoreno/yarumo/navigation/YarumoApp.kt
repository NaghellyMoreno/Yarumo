package com.naghellymoreno.yarumo.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.feature.grupo.CrearGrupoScreen
import com.naghellymoreno.yarumo.feature.grupo.GrupoViewModel
import com.naghellymoreno.yarumo.ui.components.LogoYarumo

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

/** Estructura general: barra superior con menú, contenido y barra inferior. */
@Composable
private fun AppConGrupo() {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()

    Scaffold(
        topBar = {
            BarraSuperior(onDestino = { navController.irADestinoDeMenu(it.ruta) })
        },
        bottomBar = {
            BarraInferior(
                destinoActual = entradaActual?.destination,
                onDestino = { navController.irADestinoPrincipal(it.ruta) },
            )
        },
    ) { margenes ->
        YarumoNavHost(
            navController = navController,
            modifier = Modifier
                .padding(margenes)
                .consumeWindowInsets(margenes),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraSuperior(onDestino: (DestinoMenu) -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        navigationIcon = { LogoYarumo(40.dp, Modifier.padding(start = 12.dp, end = 8.dp)) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        actions = {
            Box {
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
