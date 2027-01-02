package com.naghellymoreno.yarumo.feature.pendientes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.feature.personas.enTexto
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/** Un mes, con un punto en los días que tienen pendientes. Hecho con Compose, sin librerías. */
@Composable
internal fun CalendarioMensual(
    mes: YearMonth,
    hoy: LocalDate,
    elegido: LocalDate?,
    pendientesEn: (LocalDate) -> Int,
    onMes: (YearMonth) -> Unit,
    onDia: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primerDia = remember { WeekFields.of(ES_CO).firstDayOfWeek }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMes(mes.minusMonths(1)) }) {
                Icon(painterResource(R.drawable.ic_anterior), stringResource(R.string.calendario_anterior))
            }
            Text(
                text = mes.enTexto(),
                modifier = Modifier.weight(1f).semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = { onMes(mes.plusMonths(1)) }) {
                Icon(painterResource(R.drawable.ic_siguiente), stringResource(R.string.calendario_siguiente))
            }
        }
        // Cada día ya dice su fecha completa a TalkBack.
        Row(Modifier.clearAndSetSemantics {}) {
            repeat(7) {
                Text(
                    text = primerDia.plus(it.toLong()).getDisplayName(TextStyle.NARROW, ES_CO).uppercase(ES_CO),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        semanasDe(mes, primerDia).forEach { semana ->
            Row {
                semana.forEach { dia ->
                    if (dia == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        Dia(dia, dia == hoy, dia == elegido, pendientesEn(dia), { onDia(dia) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Dia(
    dia: LocalDate,
    esHoy: Boolean,
    elegido: Boolean,
    cantidad: Int,
    onElegir: () -> Unit,
    modifier: Modifier,
) {
    val colores = MaterialTheme.colorScheme
    val descripcion = listOfNotNull(
        dia.enTexto(),
        if (esHoy) stringResource(R.string.calendario_hoy) else null,
        if (cantidad > 0) pluralStringResource(R.plurals.especialidad_pendientes, cantidad, cantidad) else null,
    ).joinToString(", ")
    val color = if (elegido) colores.onPrimaryContainer else colores.onSurface
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (elegido) colores.primaryContainer else Color.Transparent)
            .then(
                if (esHoy) Modifier.border(BorderStroke(1.dp, colores.outline), MaterialTheme.shapes.medium) else Modifier,
            )
            .selectable(elegido, onClick = onElegir)
            .semantics { contentDescription = descripcion },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = dia.dayOfMonth.toString(),
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            textAlign = TextAlign.Center,
        )
        // Siempre ocupa su lugar, para que los números queden alineados.
        Box(Modifier.size(6.dp).background(if (cantidad > 0) color else Color.Transparent, CircleShape))
    }
}

/** Las semanas de [mes], de siete días cada una. Los días de otros meses son `null`. */
internal fun semanasDe(mes: YearMonth, primerDia: DayOfWeek): List<List<LocalDate?>> {
    val vacios = (mes.atDay(1).dayOfWeek.value - primerDia.value + 7) % 7
    val dias = List<LocalDate?>(vacios) { null } + (1..mes.lengthOfMonth()).map(mes::atDay)
    return dias.chunked(7).map { semana -> semana + List(7 - semana.size) { null } }
}

private fun YearMonth.enTexto(): String =
    format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ES_CO)).replaceFirstChar { it.uppercase(ES_CO) }
