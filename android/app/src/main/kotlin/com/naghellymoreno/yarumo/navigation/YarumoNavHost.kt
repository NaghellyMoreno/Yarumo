package com.naghellymoreno.yarumo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.feature.ajustes.AjustesScreen
import com.naghellymoreno.yarumo.feature.antecedentes.AntecedentesScreen
import com.naghellymoreno.yarumo.feature.arbol.ArbolScreen
import com.naghellymoreno.yarumo.feature.archivos.ArchivosScreen
import com.naghellymoreno.yarumo.feature.documentos.DetalleDocumentoScreen
import com.naghellymoreno.yarumo.feature.documentos.FormularioDocumentoScreen
import com.naghellymoreno.yarumo.feature.especialidades.CatalogoEspecialidadesScreen
import com.naghellymoreno.yarumo.feature.especialidades.DetalleEspecialidadScreen
import com.naghellymoreno.yarumo.feature.especialidades.EspecialidadesScreen
import com.naghellymoreno.yarumo.feature.familia.FamiliaScreen
import com.naghellymoreno.yarumo.feature.inicio.InicioPacienteScreen
import com.naghellymoreno.yarumo.feature.pacientes.SelectorPacienteScreen
import com.naghellymoreno.yarumo.feature.pendientes.DetallePendienteScreen
import com.naghellymoreno.yarumo.feature.pendientes.FormularioPendienteScreen
import com.naghellymoreno.yarumo.feature.pendientes.PendientesScreen
import com.naghellymoreno.yarumo.feature.personas.DetallePersonaScreen
import com.naghellymoreno.yarumo.feature.personas.DetallePersonaViewModel
import com.naghellymoreno.yarumo.feature.personas.FormularioPersonaScreen
import com.naghellymoreno.yarumo.feature.personas.PersonasScreen
import com.naghellymoreno.yarumo.feature.visor.VisorScreen
import java.util.UUID

@Composable
fun YarumoNavHost(
    navController: NavHostController,
    onDocumentoGuardado: () -> Unit,
    onSinRecordatorios: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Ruta.InicioPaciente,
        modifier = modifier,
    ) {
        composable<Ruta.SelectorPaciente> {
            SelectorPacienteScreen(
                onElegido = { navController.irADestinoPrincipal(Ruta.InicioPaciente) },
                onAgregar = { navController.navigate(Ruta.FormularioPersona(comoPaciente = true)) },
            )
        }
        composable<Ruta.InicioPaciente> {
            InicioPacienteScreen(
                onVerPacientes = { navController.navigate(Ruta.SelectorPaciente) },
                onAgregarPaciente = { navController.navigate(Ruta.FormularioPersona(comoPaciente = true)) },
            )
        }
        composable<Ruta.Especialidades> {
            EspecialidadesScreen(
                onEspecialidad = { navController.navigate(Ruta.DetalleEspecialidad(it.valor.toString())) },
                onGestionar = { navController.navigate(Ruta.CatalogoEspecialidades) { launchSingleTop = true } },
            )
        }
        composable<Ruta.DetalleEspecialidad> { DetalleEspecialidadScreen(onDocumento = navController::irADocumento) }
        composable<Ruta.CatalogoEspecialidades> { CatalogoEspecialidadesScreen() }
        composable<Ruta.Pendientes> {
            PendientesScreen(
                onAbrir = {
                    navController.navigate(Ruta.DetallePendiente(it.valor.toString())) { launchSingleTop = true }
                },
                onAgregar = { navController.irAFormularioPendiente(Ruta.FormularioPendiente()) },
                onReprogramar = {
                    navController.irAFormularioPendiente(
                        Ruta.FormularioPendiente(it.valor.toString(), reprogramar = true),
                    )
                },
            )
        }
        composable<Ruta.DetallePendiente> { entrada ->
            val id = entrada.toRoute<Ruta.DetallePendiente>().pendienteId
            DetallePendienteScreen(
                onEditar = { navController.irAFormularioPendiente(Ruta.FormularioPendiente(id)) },
                onReprogramar = { navController.irAFormularioPendiente(Ruta.FormularioPendiente(id, reprogramar = true)) },
            )
        }
        composable<Ruta.FormularioPendiente> {
            val cerrar = { navController.popBackStack<Ruta.FormularioPendiente>(inclusive = true) }
            FormularioPendienteScreen(
                onGuardado = { sinRecordatorios ->
                    cerrar()
                    if (sinRecordatorios) onSinRecordatorios()
                },
                onCancelar = { cerrar() },
            )
        }
        composable<Ruta.Archivos> { ArchivosScreen(onDocumento = navController::irADocumento) }
        composable<Ruta.DetalleDocumento> {
            DetalleDocumentoScreen(
                onAbrir = {
                    navController.navigate(Ruta.VisorDocumento(it.valor.toString())) { launchSingleTop = true }
                },
            )
        }
        composable<Ruta.VisorDocumento> { VisorScreen() }
        composable<Ruta.Antecedentes> { AntecedentesScreen() }
        composable<Ruta.Arbol> { ArbolScreen() }
        composable<Ruta.Familia> { FamiliaScreen() }
        composable<Ruta.Ajustes> { AjustesScreen() }
        composable<Ruta.Personas> {
            PersonasScreen(
                onPersona = { navController.navigate(Ruta.DetallePersona(it.valor.toString())) },
                onAgregar = { navController.navigate(Ruta.FormularioPersona()) },
            )
        }
        composable<Ruta.FormularioPersona> { entrada ->
            // Se nombra la ruta para que dos toques seguidos no cierren también la pantalla anterior.
            val cerrar = { navController.popBackStack<Ruta.FormularioPersona>(inclusive = true) }
            FormularioPersonaScreen(
                onGuardada = { id ->
                    if (entrada.toRoute<Ruta.FormularioPersona>().personaId == null) {
                        navController.previousBackStackEntry?.savedStateHandle?.set(PERSONA_CREADA, id.valor.toString())
                    }
                    cerrar()
                },
                onCancelar = { cerrar() },
            )
        }
        composable<Ruta.FormularioDocumento> {
            FormularioDocumentoScreen(
                onCerrar = { guardado ->
                    navController.popBackStack<Ruta.FormularioDocumento>(inclusive = true)
                    if (guardado) onDocumentoGuardado()
                },
            )
        }
        composable<Ruta.DetallePersona> { entrada ->
            val viewModel: DetallePersonaViewModel = hiltViewModel()
            AlVolverConPersona(entrada, viewModel::alCrearPersona)
            DetallePersonaScreen(
                onEditar = {
                    val id = entrada.toRoute<Ruta.DetallePersona>().personaId
                    navController.navigate(Ruta.FormularioPersona(personaId = id))
                },
                onPersona = { navController.navigate(Ruta.DetallePersona(it.valor.toString())) },
                onCrearPersona = { navController.navigate(Ruta.FormularioPersona()) },
                viewModel = viewModel,
            )
        }
    }
}

private fun NavHostController.irAFormularioPendiente(ruta: Ruta.FormularioPendiente) =
    navigate(ruta) { launchSingleTop = true }

private fun NavHostController.irADocumento(id: DocumentoId) =
    navigate(Ruta.DetalleDocumento(id.valor.toString())) { launchSingleTop = true }

private const val PERSONA_CREADA = "personaCreada"

/** Entrega una sola vez la persona que se creó en el formulario abierto desde [entrada]. */
@Composable
private fun AlVolverConPersona(entrada: NavBackStackEntry, alVolver: (PersonaId) -> Unit) {
    val creada by entrada.savedStateHandle.getStateFlow<String?>(PERSONA_CREADA, null).collectAsStateWithLifecycle()
    LaunchedEffect(creada) {
        creada?.let {
            entrada.savedStateHandle.remove<String>(PERSONA_CREADA)
            alVolver(PersonaId(UUID.fromString(it)))
        }
    }
}
