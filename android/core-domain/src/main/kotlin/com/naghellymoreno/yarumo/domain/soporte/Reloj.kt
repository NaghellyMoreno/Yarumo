package com.naghellymoreno.yarumo.domain.soporte

import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration

/** Fuente de la hora, para que las reglas con fechas se puedan probar. */
interface Reloj {
    fun ahora(): Instant

    /** Fecha actual en la zona horaria del dispositivo. */
    fun hoy(): LocalDate

    /**
     * Tiempo desde que se encendió el celular, incluido el que pasa suspendido. A diferencia de
     * [ahora], no cambia si alguien mueve la hora.
     */
    fun tiempoDesdeArranque(): Duration

    /** Identifica el arranque actual del celular: [tiempoDesdeArranque] solo se compara dentro de él. */
    fun marcaDeArranque(): Long
}
