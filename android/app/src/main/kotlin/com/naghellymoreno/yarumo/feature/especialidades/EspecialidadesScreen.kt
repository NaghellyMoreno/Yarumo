package com.naghellymoreno.yarumo.feature.especialidades

import androidx.annotation.PluralsRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun EspecialidadesScreen(
    onEspecialidad: (EspecialidadId) -> Unit,
    onGestionar: () -> Unit,
    viewModel: EspecialidadesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    estado?.let { EspecialidadesContenido(it, onEspecialidad, onGestionar) }
}

@Composable
internal fun EspecialidadesContenido(
    estado: EspecialidadesViewModel.Estado,
    onEspecialidad: (EspecialidadId) -> Unit,
    onGestionar: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TituloPantalla(stringResource(R.string.especialidades_titulo))
            if (!estado.hayPaciente) {
                Text(
                    text = stringResource(R.string.especialidades_sin_paciente),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (estado.puedeGestionar) {
                BotonDiscreto(stringResource(R.string.especialidades_gestionar), onGestionar)
            }
        }
        items(estado.especialidades, key = { it.id.valor.toString() }) { especialidad ->
            TarjetaYarumo {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEspecialidad(especialidad.id) }
                        .padding(16.dp),
                ) {
                    Text(especialidad.nombre, style = MaterialTheme.typography.titleMedium)
                    if (estado.hayPaciente) {
                        Text(
                            text = stringResource(
                                R.string.persona_datos_unidos,
                                conteo(R.plurals.especialidad_documentos, especialidad.documentos),
                                conteo(R.plurals.especialidad_pendientes, especialidad.pendientes),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun conteo(@PluralsRes texto: Int, cantidad: Int): String = pluralStringResource(texto, cantidad, cantidad)
