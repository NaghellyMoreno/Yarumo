package com.naghellymoreno.yarumo.feature.depuracion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.ui.components.BotonYarumo

/** Sección de Ajustes que solo existe en debug. Su par de `src/release` está vacío. */
@Composable
internal fun HerramientasDepuracion(viewModel: DepuracionViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val actual = estado ?: return
    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.depuracion_titulo),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        Text(stringResource(R.string.depuracion_rol), style = MaterialTheme.typography.bodyLarge)
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Rol.entries.forEach { rol ->
                FilterChip(
                    selected = rol == actual.rol,
                    onClick = { viewModel.elegirRol(rol) },
                    label = {
                        Text(
                            stringResource(
                                when (rol) {
                                    Rol.ADMINISTRADOR -> R.string.depuracion_administrador
                                    Rol.COLABORADOR -> R.string.depuracion_colaborador
                                    Rol.LECTOR -> R.string.depuracion_lector
                                },
                            ),
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        BotonYarumo(
            texto = stringResource(R.string.depuracion_ejemplo),
            onClick = viewModel::cargarEjemplo,
            modifier = Modifier.fillMaxWidth(),
            habilitado = !actual.carga.ocupada,
        )
        Text(stringResource(R.string.depuracion_ejemplo_detalle), style = MaterialTheme.typography.bodyMedium)
        BotonYarumo(
            texto = stringResource(R.string.depuracion_galeria),
            onClick = viewModel::cargarGaleria,
            modifier = Modifier.fillMaxWidth(),
            habilitado = !actual.carga.ocupada,
        )
        Text(stringResource(R.string.depuracion_galeria_detalle), style = MaterialTheme.typography.bodyMedium)
        actual.carga.aviso?.let {
            Text(
                text = stringResource(it),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
