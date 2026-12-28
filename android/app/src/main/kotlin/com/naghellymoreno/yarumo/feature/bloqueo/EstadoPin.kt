package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.annotation.StringRes
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.ConsultarEspera
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Lo que muestra el teclado. Lleva cuántos dígitos hay, nunca cuáles. */
data class EstadoPin(
    val digitos: Int = 0,
    val ocupado: Boolean = false,
    val error: ErrorPin? = null,
    val esperaSegundos: Long = 0,
) {
    val puedeEscribir: Boolean get() = !ocupado && esperaSegundos == 0L
    val puedeConfirmar: Boolean get() = puedeEscribir && digitos >= Pin.MINIMO_DIGITOS
}

enum class ErrorPin(@StringRes val texto: Int) {
    FORMATO(R.string.pin_error_formato),
    OBVIO(R.string.pin_error_obvio),
    INCORRECTO(R.string.pin_error_incorrecto),
    NO_COINCIDE(R.string.pin_error_no_coincide),
    ALMACEN(R.string.pin_error_almacen),
}

/** `null` en la espera por intentos, que se muestra con su cuenta regresiva y no como error. */
internal fun ErrorDominio.aErrorPin(): ErrorPin? = when (this) {
    is ErrorDominio.EsperaPorIntentos -> null
    ErrorDominio.PinFormatoInvalido -> ErrorPin.FORMATO
    ErrorDominio.PinObvio -> ErrorPin.OBVIO
    ErrorDominio.PinIncorrecto -> ErrorPin.INCORRECTO
    else -> ErrorPin.ALMACEN
}

/** Dígitos que se están escribiendo. Solo viven en memoria: no van a SavedStateHandle. */
internal class PinEnEdicion {
    var texto: String = ""
        private set

    fun agregar(digito: Int) {
        if (texto.length < Pin.MAXIMO_DIGITOS) texto += digito
    }

    fun borrar() {
        texto = texto.dropLast(1)
    }

    /** Devuelve lo escrito y lo olvida. */
    fun sacar(): String = texto.also { texto = "" }
}

/** Segundos que faltan, una vez por segundo, hasta emitir 0. */
internal fun ConsultarEspera.cuentaRegresiva(): Flow<Long> = flow {
    do {
        val restante = this@cuentaRegresiva()
        emit((restante + 999.milliseconds).inWholeSeconds)
        if (restante > Duration.ZERO) delay(minOf(restante, 1.seconds))
    } while (restante > Duration.ZERO)
}

/** Devuelve `null` si el almacén o el Keystore fallan: la app avisa y sigue bloqueada. */
internal suspend fun <T : Any> siSePuede(bloque: suspend () -> T): T? = try {
    bloque()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}
