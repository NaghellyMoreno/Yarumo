package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.feature.recordatorios.AccionPendiente
import com.naghellymoreno.yarumo.feature.recordatorios.SeccionRecordatorios
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun DetallePendienteScreen(
    onEditar: () -> Unit,
    onReprogramar: () -> Unit,
    viewModel: DetallePendienteViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val accion by viewModel.accion.collectAsStateWithLifecycle()
    var confirmando by rememberSaveable { mutableStateOf(false) }

    val detalle = estado as? DetallePendienteViewModel.Estado.Detalle
    LaunchedEffect(accion, detalle != null) {
        if (accion == null || detalle == null) return@LaunchedEffect
        viewModel.alAtenderAccion()
        // Pudo completarse desde que llegó la notificación, o ser de alguien que solo puede verlo.
        if (!detalle.porHacer || !detalle.puedeEditar) return@LaunchedEffect
        when (accion) {
            AccionPendiente.REALIZAR.name -> confirmando = true
            AccionPendiente.REPROGRAMAR.name -> onReprogramar()
        }
    }

    when {
        estado == DetallePendienteViewModel.Estado.NoExiste -> Text(
            text = stringResource(R.string.error_pendiente_no_encontrado),
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        detalle != null -> DetallePendienteContenido(
            detalle, error, onRealizado = { confirmando = true }, onReprogramar, onEditar, viewModel::recordar,
        )
    }
    if (confirmando && detalle != null) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text(stringResource(R.string.pendiente_realizado_titulo)) },
            text = { Text(detalle.pendiente.titulo) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmando = false
                        viewModel.marcarRealizado()
                    },
                ) { Text(stringResource(R.string.pendiente_marcar_realizado)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmando = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
}

@Composable
internal fun DetallePendienteContenido(
    detalle: DetallePendienteViewModel.Estado.Detalle,
    @StringRes error: Int?,
    onRealizado: () -> Unit,
    onReprogramar: () -> Unit,
    onEditar: () -> Unit,
    onRecordar: (Set<Antelacion>) -> Unit,
) {
    val pendiente = detalle.pendiente
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TituloPantalla(pendiente.titulo, Modifier.padding(horizontal = 24.dp))
        if (detalle.puedeEditar) {
            FlowRow(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (detalle.porHacer) {
                    BotonYarumo(stringResource(R.string.pendiente_marcar_realizado), onRealizado)
                    BotonDiscreto(stringResource(R.string.pendiente_reprogramar), onReprogramar)
                }
                BotonDiscreto(stringResource(R.string.detalle_editar), onEditar)
            }
        }
        error?.let {
            Text(
                text = stringResource(it),
                modifier = Modifier.padding(horizontal = 24.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        TarjetaYarumo(Modifier.padding(horizontal = 24.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Dato(R.string.persona_paciente, detalle.paciente)
                Dato(R.string.pendiente_fecha, pendiente.cuando())
                Dato(R.string.documento_tipo, stringResource(pendiente.tipo.texto))
                Dato(R.string.documento_especialidad, detalle.especialidad)
                pendiente.lugar?.let { Dato(R.string.pendiente_lugar, it) }
                pendiente.notas?.let { Dato(R.string.formulario_notas, it) }
                Dato(R.string.documento_estado, stringResource(pendiente.estado.texto))
            }
        }
        if (detalle.porHacer) {
            SeccionRecordatorios(
                conFecha = pendiente.fechaHora != null,
                todoElDia = pendiente.todoElDia,
                activas = detalle.activas,
                elegibles = detalle.elegibles,
                onCambio = onRecordar,
            )
        }
    }
}

@Composable
private fun Dato(@StringRes nombre: Int, valor: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(nombre),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}
