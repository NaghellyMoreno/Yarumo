package com.naghellymoreno.yarumo.feature.personas

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun PersonasScreen(
    onPersona: (PersonaId) -> Unit,
    onAgregar: () -> Unit,
    viewModel: PersonasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val actual = estado ?: return
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 24.dp)) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TituloPantalla(stringResource(R.string.personas_titulo))
                Filtros(actual.filtro, viewModel::filtrar)
                BotonYarumo(stringResource(R.string.personas_agregar), onAgregar, Modifier.fillMaxWidth())
            }
        }
        if (actual.personas.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.personas_vacio),
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        items(actual.personas, key = { it.id.valor.toString() }) { persona ->
            val tipo = if (persona.esPaciente) R.string.persona_paciente else R.string.persona_pariente
            FilaPersona(
                persona = persona,
                detalle = stringResource(R.string.persona_datos_unidos, stringResource(tipo), persona.descripcion()),
                onClick = { onPersona(persona.id) },
            )
        }
    }
}

@Composable
private fun Filtros(elegido: FiltroPersonas, onElegir: (FiltroPersonas) -> Unit) {
    // Baja de línea si la letra es grande.
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FiltroPersonas.entries.forEach { filtro ->
            FilterChip(
                selected = filtro == elegido,
                onClick = { onElegir(filtro) },
                label = { Text(stringResource(filtro.texto)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@get:StringRes
private val FiltroPersonas.texto: Int
    get() = when (this) {
        FiltroPersonas.TODAS -> R.string.personas_filtro_todas
        FiltroPersonas.PACIENTES -> R.string.personas_filtro_pacientes
        FiltroPersonas.PARIENTES -> R.string.personas_filtro_parientes
    }
