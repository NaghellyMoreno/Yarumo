package com.naghellymoreno.yarumo.feature.pendientes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo

/** [onRealizado] y [onReprogramar] solo se pasan en los vencidos, y solo a quien puede editar. */
@Composable
internal fun FilaPendiente(
    pendiente: Pendiente,
    especialidad: String?,
    onAbrir: () -> Unit,
    onRealizado: (() -> Unit)? = null,
    onReprogramar: (() -> Unit)? = null,
) {
    TarjetaYarumo {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onAbrir)
                .heightIn(min = 64.dp)
                .padding(16.dp),
        ) {
            Text(pendiente.titulo, style = MaterialTheme.typography.bodyLarge)
            listOfNotNull(
                pendiente.cuando(),
                listOfNotNull(stringResource(pendiente.tipo.texto), especialidad).joinToString(" · "),
                pendiente.lugar,
            ).forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onRealizado != null && onReprogramar != null) {
            FlowRow(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonDiscreto(stringResource(R.string.pendiente_marcar_realizado), onRealizado)
                BotonDiscreto(stringResource(R.string.pendiente_reprogramar), onReprogramar)
            }
        }
    }
}
