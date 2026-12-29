package com.naghellymoreno.yarumo.feature.pacientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.feature.personas.PersonaResumen
import com.naghellymoreno.yarumo.feature.personas.descripcion
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun SelectorPacienteScreen(
    onElegido: () -> Unit,
    onAgregar: () -> Unit,
    viewModel: PacientesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    estado?.let { actual ->
        SelectorPacienteContenido(actual, onElegir = { viewModel.elegir(it, onElegido) }, onAgregar = onAgregar)
    }
}

@Composable
internal fun SelectorPacienteContenido(
    estado: PacientesViewModel.Estado,
    onElegir: (PersonaId) -> Unit,
    onAgregar: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { TituloPantalla(stringResource(R.string.selector_paciente_titulo)) }
        if (estado.errorAlElegir) {
            item { ErrorAlElegir() }
        }
        if (estado.pacientes.isEmpty()) {
            item { Text(stringResource(R.string.pacientes_vacio), style = MaterialTheme.typography.bodyLarge) }
        }
        items(estado.pacientes, key = { it.id.valor.toString() }) { paciente ->
            TarjetaPaciente(paciente, elegido = paciente.id == estado.elegidoId) { onElegir(paciente.id) }
        }
        item { BotonYarumo(stringResource(R.string.pacientes_agregar), onAgregar, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun TarjetaPaciente(paciente: PersonaResumen, elegido: Boolean, onClick: () -> Unit) {
    TarjetaYarumo(
        Modifier
            .clip(MaterialTheme.shapes.large)
            .selectable(elegido, role = Role.Button, onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(paciente.nombre, style = MaterialTheme.typography.titleLarge)
            Text(paciente.descripcion(), style = MaterialTheme.typography.bodyLarge)
            // Las citas llegan con los pendientes (T-18).
            Text(
                text = stringResource(R.string.pacientes_sin_cita),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (elegido) {
                Text(
                    text = stringResource(R.string.pacientes_elegido),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun ErrorAlElegir(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.pacientes_error_elegir),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}
