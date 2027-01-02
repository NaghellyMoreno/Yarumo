package com.naghellymoreno.yarumo.feature.recordatorios

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.Interruptor

/**
 * Recordatorios de este celular. Al activar el primero explica y pide el permiso de notificaciones y, si el
 * fabricante suele detener las apps, muestra la guía.
 */
@Composable
internal fun SeccionRecordatorios(
    conFecha: Boolean,
    todoElDia: Boolean,
    activas: Set<Antelacion>,
    elegibles: List<Antelacion>,
    onCambio: (Set<Antelacion>) -> Unit,
    guia: GuiaFabricanteViewModel = hiltViewModel(),
) {
    val contexto = LocalContext.current
    val guiaDisponible by guia.disponible.collectAsStateWithLifecycle()
    val fabricante = remember { fabricanteQueLimita(Build.MANUFACTURER) }
    var permitidas by remember { mutableStateOf(notificacionesPermitidas(contexto)) }
    var explicando by rememberSaveable { mutableStateOf<Antelacion?>(null) }
    var pidiendo by rememberSaveable { mutableStateOf<Antelacion?>(null) }
    var mostrandoGuia by rememberSaveable { mutableStateOf(false) }

    fun aplicar(antelacion: Antelacion, activar: Boolean) {
        // Lo que ya no se ve no debe quedar activo sin que se note.
        val visibles = activas.intersect(elegibles.toSet())
        onCambio(if (activar) visibles + antelacion else visibles - antelacion)
        if (activar && fabricante != null && guiaDisponible) mostrandoGuia = true
    }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permitidas = notificacionesPermitidas(contexto)
        // Si lo negó, el recordatorio queda activo con una advertencia: puede permitirlas después.
        pidiendo?.let { antelacion -> aplicar(antelacion, activar = true) }
        pidiendo = null
    }
    // La persona pudo cambiarlas en los ajustes del celular.
    LifecycleResumeEffect(contexto) {
        permitidas = notificacionesPermitidas(contexto)
        onPauseOrDispose { }
    }

    Column {
        Text(
            text = stringResource(R.string.recordatorios_titulo),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        when {
            !conFecha -> Nota(R.string.recordatorios_sin_fecha)
            elegibles.isEmpty() -> Nota(R.string.recordatorios_ya_paso)
            else -> {
                elegibles.forEach { antelacion ->
                    Interruptor(
                        titulo = antelacion.texto(todoElDia),
                        detalle = null,
                        activo = antelacion in activas,
                        habilitado = true,
                        onCambio = { activar ->
                            if (activar && activas.isEmpty() && !permisoNotificacionesConcedido(contexto)) {
                                explicando = antelacion
                            } else {
                                aplicar(antelacion, activar)
                            }
                        },
                    )
                }
                if (Antelacion.A_LA_HORA !in elegibles) {
                    Nota(if (todoElDia) R.string.recordatorios_tambien_dia else R.string.recordatorios_tambien_hora)
                }
            }
        }
        if (activas.isNotEmpty() && !permitidas) {
            Text(
                text = stringResource(R.string.recordatorios_sin_permiso),
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            BotonDiscreto(
                stringResource(R.string.recordatorios_abrir_ajustes),
                {
                    contexto.abrirAjuste(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName),
                    )
                },
                Modifier.padding(horizontal = 12.dp),
            )
        }
    }

    explicando?.let { antelacion ->
        AlertDialog(
            onDismissRequest = { explicando = null },
            title = { Text(stringResource(R.string.permiso_avisos_titulo)) },
            text = { Text(stringResource(R.string.permiso_avisos_texto)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pidiendo = antelacion
                        explicando = null
                        // Solo se llega aquí en Android 13 o posterior: antes no existe este permiso.
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                ) { Text(stringResource(R.string.accion_continuar)) }
            },
            dismissButton = {
                TextButton(onClick = { explicando = null }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
    if (mostrandoGuia && fabricante != null) {
        GuiaFabricanteDialogo(
            fabricante,
            onNoVolver = {
                mostrandoGuia = false
                guia.noVolverAMostrar()
            },
            onDespues = { mostrandoGuia = false },
        )
    }
}

@Composable
private fun Nota(@StringRes texto: Int) {
    Text(
        text = stringResource(texto),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@StringRes
private fun Antelacion.texto(todoElDia: Boolean): Int = when (this) {
    Antelacion.UN_DIA_ANTES -> if (todoElDia) R.string.recordatorio_dia_anterior else R.string.recordatorio_un_dia
    Antelacion.DOS_HORAS_ANTES -> R.string.recordatorio_dos_horas
    Antelacion.A_LA_HORA -> if (todoElDia) R.string.recordatorio_mismo_dia else R.string.recordatorio_a_la_hora
}
