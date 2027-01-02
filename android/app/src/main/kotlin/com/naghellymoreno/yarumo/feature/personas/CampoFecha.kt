package com.naghellymoreno.yarumo.feature.personas

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Fecha opcional. Se escribe con el teclado; el calendario es la alternativa. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CampoFecha(
    @StringRes titulo: Int,
    fecha: LocalDate?,
    onCambio: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes error: Int? = null,
    /** Para fechas que aún no llegan: empieza en el calendario y permite años futuros. */
    futura: Boolean = false,
    abiertoAlInicio: Boolean = false,
) {
    var abierto by rememberSaveable { mutableStateOf(abiertoAlInicio) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { abierto = true }
            .heightIn(min = 64.dp)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(titulo), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = fecha?.enTexto() ?: stringResource(R.string.fecha_sin_registrar),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (error != null) {
            Text(
                text = stringResource(error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (abierto) {
        // El selector de Material trabaja en milisegundos UTC.
        val seleccion = rememberDatePickerState(
            initialSelectedDateMillis = fecha?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
            yearRange = PRIMER_ANIO..LocalDate.now().year + if (futura) ANIOS_FUTUROS else 0,
            initialDisplayMode = if (futura) DisplayMode.Picker else DisplayMode.Input,
        )
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        seleccion.selectedDateMillis?.let {
                            onCambio(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        abierto = false
                    },
                    enabled = seleccion.selectedDateMillis != null,
                ) { Text(stringResource(R.string.accion_aceptar)) }
            },
            dismissButton = {
                if (fecha != null) {
                    TextButton(
                        onClick = {
                            onCambio(null)
                            abierto = false
                        },
                    ) { Text(stringResource(R.string.fecha_quitar)) }
                }
                TextButton(onClick = { abierto = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        ) {
            DatePicker(seleccion, Modifier.verticalScroll(rememberScrollState()))
        }
    }
}

private const val PRIMER_ANIO = 1850
private const val ANIOS_FUTUROS = 10
