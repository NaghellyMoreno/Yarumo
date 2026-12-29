package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.seguridad.Pin

/** Un círculo por dígito posible. TalkBack anuncia cuántos hay escritos, no cuáles. */
@Composable
internal fun IndicadorPin(digitos: Int, modifier: Modifier = Modifier) {
    val descripcion = pluralStringResource(R.plurals.pin_digitos_escritos, digitos, digitos)
    val relleno = MaterialTheme.colorScheme.onSurface
    val borde = MaterialTheme.colorScheme.outline
    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = descripcion
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(Pin.MAXIMO_DIGITOS) { posicion ->
            Box(
                Modifier
                    .size(18.dp)
                    .then(
                        if (posicion < digitos) {
                            Modifier.background(relleno, CircleShape)
                        } else {
                            Modifier.border(2.dp, borde, CircleShape)
                        },
                    ),
            )
        }
    }
}
