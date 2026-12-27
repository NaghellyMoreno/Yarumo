package com.naghellymoreno.yarumo.domain.soporte

import java.time.Instant
import java.time.LocalDate

/** Fuente de la hora, para que las reglas con fechas se puedan probar. */
interface Reloj {
    fun ahora(): Instant

    /** Fecha actual en la zona horaria del dispositivo. */
    fun hoy(): LocalDate
}
