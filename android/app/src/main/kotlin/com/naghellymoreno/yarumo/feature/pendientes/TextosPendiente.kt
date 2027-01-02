package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.modelo.dia
import com.naghellymoreno.yarumo.feature.personas.enTexto
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal val ES_CO: Locale = Locale.forLanguageTag("es-CO")

@get:StringRes
internal val TipoPendiente.texto: Int
    get() = when (this) {
        TipoPendiente.EXAMEN -> R.string.pendiente_examen
        TipoPendiente.CONSULTA -> R.string.pendiente_consulta
        TipoPendiente.CITA -> R.string.pendiente_cita
        TipoPendiente.PROCEDIMIENTO -> R.string.pendiente_procedimiento
        TipoPendiente.MEDICAMENTO_POR_RECLAMAR -> R.string.pendiente_medicamento
    }

@get:StringRes
internal val EstadoPendiente.texto: Int
    get() = when (this) {
        EstadoPendiente.PENDIENTE -> R.string.pendiente_estado_pendiente
        EstadoPendiente.REALIZADO -> R.string.pendiente_estado_realizado
        EstadoPendiente.CANCELADO -> R.string.pendiente_estado_cancelado
    }

/** Fecha con hora, o solo la fecha si es de todo el día. */
@Composable
internal fun Pendiente.cuando(): String {
    val fecha = fechaHora ?: return stringResource(R.string.documento_sin_fecha)
    val zona = ZoneId.systemDefault()
    return if (todoElDia) {
        stringResource(R.string.pendiente_fecha_todo_el_dia, checkNotNull(dia(zona)).enTexto())
    } else {
        fecha.enTexto(zona)
    }
}

private fun Instant.enTexto(zona: ZoneId): String = atZone(zona).format(
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT).withLocale(ES_CO),
)

internal fun LocalTime.enTexto(): String =
    format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(ES_CO))

/** Para que lo que depende de la hora se mueva solo mientras la pantalla está abierta. */
internal fun cadaMinuto(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(60_000)
    }
}
