package com.naghellymoreno.yarumo.feature.recordatorios

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.Interruptor

/** Sección de Ajustes. Va dentro de una columna que se desplaza. */
@Composable
internal fun AjustesRecordatorios(viewModel: AjustesRecordatoriosViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var explicando by rememberSaveable { mutableStateOf(false) }
    LifecycleStartEffect(viewModel) {
        viewModel.alMostrar()
        onStopOrDispose { }
    }

    val actual = estado ?: return
    Text(
        text = stringResource(R.string.ajustes_recordatorios),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    Interruptor(
        titulo = R.string.ajustes_recordar_ajenos,
        detalle = R.string.ajustes_recordar_ajenos_detalle,
        activo = actual.recordarAjenos,
        habilitado = true,
        onCambio = viewModel::recordarAjenos,
    )
    Interruptor(
        titulo = R.string.ajustes_puntuales,
        detalle = R.string.ajustes_puntuales_detalle,
        activo = actual.puntuales,
        habilitado = true,
        onCambio = { activar ->
            if (activar && !actual.permisoConcedido) explicando = true else viewModel.usarPuntuales(activar)
        },
    )

    if (explicando) {
        AlertDialog(
            onDismissRequest = { explicando = false },
            title = { Text(stringResource(R.string.permiso_alarmas_titulo)) },
            text = { Text(stringResource(R.string.permiso_alarmas_texto)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        explicando = false
                        viewModel.usarPuntuales(true)
                        contexto.pedirAlarmasExactas()
                    },
                ) { Text(stringResource(R.string.recordatorios_abrir_ajustes)) }
            },
            dismissButton = {
                TextButton(onClick = { explicando = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
}

/** Antes de Android 12 el permiso no existe y nunca se llega aquí. */
private fun Context.pedirAlarmasExactas() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    abrirAjuste(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", packageName, null)))
}
