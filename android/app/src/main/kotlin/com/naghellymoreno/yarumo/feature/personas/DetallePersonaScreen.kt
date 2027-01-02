package com.naghellymoreno.yarumo.feature.personas

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun DetallePersonaScreen(
    onEditar: () -> Unit,
    onPersona: (PersonaId) -> Unit,
    onCrearPersona: () -> Unit,
    viewModel: DetallePersonaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (val actual = estado) {
        DetallePersonaViewModel.Estado.Cargando -> Unit
        DetallePersonaViewModel.Estado.NoExiste -> Text(
            text = stringResource(R.string.error_no_encontrado),
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        is DetallePersonaViewModel.Estado.Detalle -> {
            Detalle(
                detalle = actual,
                onEditar = onEditar,
                onPersona = onPersona,
                onVincular = viewModel::vincular,
                onCrear = {
                    viewModel.esperarPersonaNueva(it)
                    onCrearPersona()
                },
            )
            actual.aviso?.let { AvisoVinculo(it, viewModel::cerrarAviso) }
        }
    }
}

@Composable
private fun Detalle(
    detalle: DetallePersonaViewModel.Estado.Detalle,
    onEditar: () -> Unit,
    onPersona: (PersonaId) -> Unit,
    onVincular: (TipoVinculo, PersonaId) -> Unit,
    onCrear: (TipoVinculo) -> Unit,
) {
    var eligiendoProgenitor by rememberSaveable { mutableStateOf(false) }
    var eligiendoPareja by rememberSaveable { mutableStateOf(false) }
    val margen = Modifier.padding(horizontal = 24.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TituloPantalla(detalle.persona.nombreCompleto, margen)
        Datos(detalle)
        BotonDiscreto(stringResource(R.string.detalle_editar), onEditar, margen)

        Seccion(R.string.detalle_progenitores, detalle.progenitores.isEmpty()) {
            detalle.progenitores.forEach { (persona, tipo) ->
                val textoTipo = when (tipo) {
                    TipoFiliacion.BIOLOGICA -> R.string.filiacion_biologica
                    TipoFiliacion.ADOPTIVA -> R.string.filiacion_adoptiva
                }
                FilaPersona(
                    persona = persona,
                    detalle = stringResource(
                        R.string.persona_datos_unidos,
                        stringResource(textoTipo),
                        persona.descripcion(),
                    ),
                    onClick = { onPersona(persona.id) },
                )
            }
        }
        BotonDiscreto(stringResource(R.string.detalle_agregar_progenitor), { eligiendoProgenitor = true }, margen)

        Seccion(R.string.detalle_hijos, detalle.hijos.isEmpty()) {
            detalle.hijos.forEach { FilaPersona(it, it.descripcion(), onClick = { onPersona(it.id) }) }
        }

        Seccion(R.string.detalle_pareja, detalle.parejas.isEmpty()) {
            detalle.parejas.forEach { FilaPersona(it, it.descripcion(), onClick = { onPersona(it.id) }) }
        }
        BotonDiscreto(stringResource(R.string.detalle_registrar_pareja), { eligiendoPareja = true }, margen)
    }

    if (eligiendoProgenitor || eligiendoPareja) {
        val cerrar = {
            eligiendoProgenitor = false
            eligiendoPareja = false
        }
        ElegirPersona(
            nombre = detalle.persona.nombreCompleto,
            comoPareja = eligiendoPareja,
            candidatas = detalle.candidatas,
            onElegir = { tipo, id ->
                cerrar()
                onVincular(tipo, id)
            },
            onCrear = {
                cerrar()
                onCrear(it)
            },
            onCerrar = cerrar,
        )
    }
}

@Composable
private fun Datos(detalle: DetallePersonaViewModel.Estado.Detalle) {
    val persona = detalle.persona
    TarjetaYarumo(Modifier.padding(horizontal = 24.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(if (persona.esPaciente) R.string.persona_paciente else R.string.persona_pariente),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(textoEdad(detalle.edad), style = MaterialTheme.typography.bodyLarge)
            Dato(R.string.formulario_sexo, stringResource(persona.sexo.texto))
            Dato(
                R.string.formulario_nacimiento,
                persona.fechaNacimiento?.enTexto() ?: stringResource(R.string.fecha_sin_registrar),
            )
            if (persona.fallecido) {
                Dato(
                    R.string.formulario_fallecimiento,
                    persona.fechaFallecimiento?.enTexto() ?: stringResource(R.string.fecha_sin_registrar),
                )
            }
            persona.notas?.let { Dato(R.string.formulario_notas, it) }
        }
    }
}

@Composable
internal fun Dato(@StringRes titulo: Int, valor: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(titulo),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Seccion(@StringRes titulo: Int, vacia: Boolean, contenido: @Composable () -> Unit) {
    Text(
        text = stringResource(titulo),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    if (vacia) {
        Text(
            text = stringResource(R.string.detalle_ninguno),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        contenido()
    }
}

@Composable
private fun AvisoVinculo(aviso: DetallePersonaViewModel.Aviso, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.vinculo_error_titulo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(aviso.texto))
                aviso.quedoGuardada?.let { Text(stringResource(R.string.vinculo_quedo_guardada, it)) }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.accion_entendido)) } },
    )
}
