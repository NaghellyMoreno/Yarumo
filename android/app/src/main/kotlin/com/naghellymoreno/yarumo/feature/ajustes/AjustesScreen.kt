package com.naghellymoreno.yarumo.feature.ajustes

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.AvisoHuella
import com.naghellymoreno.yarumo.feature.bloqueo.PantallaSobreTodo
import com.naghellymoreno.yarumo.feature.bloqueo.pedirHuella

/** Por ahora solo la sección de bloqueo; las demás llegan con sus tareas. */
@Composable
fun AjustesScreen(
    viewModel: AjustesViewModel = hiltViewModel(),
    cambiarPin: CambiarPinViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val actividad = LocalActivity.current as FragmentActivity
    var eligiendoTiempo by rememberSaveable { mutableStateOf(false) }
    var cambiandoPin by rememberSaveable { mutableStateOf(false) }
    var pinCambiado by rememberSaveable { mutableStateOf(false) }
    var avisoHuella by rememberSaveable { mutableStateOf<Int?>(null) }

    LifecycleStartEffect(viewModel) {
        viewModel.alMostrar()
        onStopOrDispose { }
    }

    val actual = estado ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.ajustes_titulo),
            modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.ajustes_bloqueo),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        Opcion(
            titulo = R.string.ajustes_cambiar_pin,
            detalle = null,
            modifier = Modifier.clickable(role = Role.Button) {
                pinCambiado = false
                cambiarPin.reiniciar()
                cambiandoPin = true
            },
        )
        if (pinCambiado) {
            Text(
                text = stringResource(R.string.cambiar_pin_listo),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Interruptor(
            titulo = R.string.ajustes_huella,
            detalle = if (actual.huellaDisponible) R.string.ajustes_huella_detalle else R.string.ajustes_huella_no_disponible,
            activo = actual.huellaActiva,
            // Si ya estaba activa se puede apagar aunque el celular ya no tenga huellas.
            habilitado = actual.huellaDisponible || actual.huellaActiva,
            onCambio = { activar ->
                avisoHuella = null
                if (activar) {
                    actividad.pedirHuella(
                        titulo = R.string.huella_titulo_activar,
                        onExito = viewModel::activarHuella,
                        onError = { avisoHuella = it },
                    )
                } else {
                    viewModel.desactivarHuella()
                }
            },
        )
        avisoHuella?.let { AvisoHuella(it, Modifier.padding(horizontal = 24.dp)) }
        Opcion(
            titulo = R.string.ajustes_tiempo_bloqueo,
            detalle = actual.tiempoBloqueo.texto,
            modifier = Modifier.clickable(role = Role.Button) { eligiendoTiempo = true },
        )
        Interruptor(
            titulo = R.string.ajustes_capturas,
            detalle = R.string.ajustes_capturas_detalle,
            activo = actual.permitirCapturas,
            habilitado = true,
            onCambio = viewModel::permitirCapturas,
        )
    }

    if (eligiendoTiempo) {
        ElegirTiempo(
            elegido = actual.tiempoBloqueo,
            onElegir = {
                viewModel.cambiarTiempo(it)
                eligiendoTiempo = false
            },
            onCancelar = { eligiendoTiempo = false },
        )
    }
    if (cambiandoPin) {
        val cerrar = {
            cambiandoPin = false
            cambiarPin.reiniciar()
        }
        PantallaSobreTodo(onAtras = cerrar) {
            CambiarPinScreen(
                viewModel = cambiarPin,
                onCancelar = cerrar,
                onListo = {
                    pinCambiado = true
                    cerrar()
                },
            )
        }
    }
}

@Composable
private fun Opcion(
    @StringRes titulo: Int,
    @StringRes detalle: Int?,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(titulo), style = MaterialTheme.typography.bodyLarge)
            if (detalle != null) {
                Text(
                    text = stringResource(detalle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        control()
    }
}

/** Toda la fila es el control: así TalkBack lee el título junto con su estado. */
@Composable
private fun Interruptor(
    @StringRes titulo: Int,
    @StringRes detalle: Int,
    activo: Boolean,
    habilitado: Boolean,
    onCambio: (Boolean) -> Unit,
) {
    Opcion(
        titulo = titulo,
        detalle = detalle,
        modifier = Modifier.toggleable(activo, enabled = habilitado, role = Role.Switch, onValueChange = onCambio),
    ) {
        Switch(
            checked = activo,
            onCheckedChange = null,
            enabled = habilitado,
            // El borde neutro separa el verde suave del fondo (3:1).
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimaryContainer,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                checkedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

@Composable
private fun ElegirTiempo(elegido: TiempoBloqueo, onElegir: (TiempoBloqueo) -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.ajustes_tiempo_bloqueo)) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                TiempoBloqueo.entries.forEach { tiempo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(tiempo == elegido, role = Role.RadioButton) { onElegir(tiempo) },
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = tiempo == elegido, onClick = null)
                        Text(stringResource(tiempo.texto), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}

@get:StringRes
private val TiempoBloqueo.texto: Int
    get() = when (this) {
        TiempoBloqueo.INMEDIATO -> R.string.tiempo_inmediato
        TiempoBloqueo.UN_MINUTO -> R.string.tiempo_1_minuto
        TiempoBloqueo.CINCO_MINUTOS -> R.string.tiempo_5_minutos
        TiempoBloqueo.QUINCE_MINUTOS -> R.string.tiempo_15_minutos
    }
