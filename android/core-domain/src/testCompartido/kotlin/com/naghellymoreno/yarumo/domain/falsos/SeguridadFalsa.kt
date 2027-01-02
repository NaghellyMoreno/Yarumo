package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.EstadoSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.domain.seguridad.PinProtegido
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.toJavaDuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Reloj que solo avanza cuando la prueba lo pide. */
class RelojFalso : Reloj {
    private var instante = Instant.parse("2026-06-15T15:00:00Z")
    private var desdeArranque = 2.hours
    private var marca = 1L

    fun avanzar(tiempo: Duration) {
        instante += tiempo.toJavaDuration()
        desdeArranque += tiempo
    }

    /** El usuario mueve la hora en los ajustes del celular. */
    fun cambiarHora(diferencia: Duration) {
        instante += diferencia.toJavaDuration()
    }

    fun reiniciarCelular() {
        desdeArranque = Duration.ZERO
        marca++
    }

    override fun ahora(): Instant = instante

    override fun hoy(): LocalDate = instante.atZone(ZoneOffset.UTC).toLocalDate()

    override fun zona(): ZoneId = ZoneOffset.UTC

    override fun tiempoDesdeArranque(): Duration = desdeArranque

    override fun marcaDeArranque(): Long = marca
}

class AlmacenSeguridadEnMemoria(inicial: EstadoSeguridad = EstadoSeguridad()) : AlmacenSeguridad {
    override val estado = MutableStateFlow(inicial)

    override suspend fun actualizar(cambio: (EstadoSeguridad) -> EstadoSeguridad): EstadoSeguridad {
        estado.update(cambio)
        return estado.value
    }
}

/** Hash sin seguridad, solo para que las pruebas sean rápidas. */
class HashPinFalso : HashPin {
    var verificaciones = 0
        private set

    override suspend fun proteger(pin: Pin) = PinProtegido(pin.digitos.reversed().toByteArray(), byteArrayOf(1), 1)

    override suspend fun verificar(pin: Pin, guardado: PinProtegido): Boolean {
        verificaciones++
        return proteger(pin).hash.contentEquals(guardado.hash)
    }
}
