package com.naghellymoreno.yarumo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Opciones de un filtro, en chips. Se pueden elegir varias. */
@Composable
internal fun <T> GrupoFiltro(
    @StringRes titulo: Int,
    opciones: List<T>,
    nombre: @Composable (T) -> String,
    elegida: (T) -> Boolean,
    onAlternar: (T) -> Unit,
) {
    if (opciones.isEmpty()) return
    Text(
        text = stringResource(titulo),
        modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
    FlowRow(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach {
            FilterChip(
                selected = elegida(it),
                onClick = { onAlternar(it) },
                label = { Text(nombre(it)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

internal fun <T> Set<T>.alternar(valor: T): Set<T> = if (valor in this) this - valor else this + valor
