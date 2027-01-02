package com.naghellymoreno.yarumo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun Opcion(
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
internal fun Interruptor(
    @StringRes titulo: Int,
    @StringRes detalle: Int?,
    activo: Boolean,
    habilitado: Boolean,
    onCambio: (Boolean) -> Unit,
) {
    Opcion(
        titulo = titulo,
        detalle = detalle,
        modifier = Modifier.toggleable(activo, enabled = habilitado, role = Role.Switch, onValueChange = onCambio),
    ) {
        InterruptorVisual(activo, habilitado)
    }
}

/** Solo el dibujo: el toque lo recibe la fila que lo contiene. */
@Composable
internal fun InterruptorVisual(activo: Boolean, habilitado: Boolean) {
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
