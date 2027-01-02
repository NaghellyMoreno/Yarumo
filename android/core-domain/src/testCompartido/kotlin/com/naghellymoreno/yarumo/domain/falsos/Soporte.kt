package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.time.Duration

class RelojFijo(
    private val instante: Instant = Instant.parse("2026-06-15T15:00:00Z"),
    private val zona: ZoneId = ZoneId.of("America/Bogota"),
) : Reloj {
    override fun ahora(): Instant = instante

    override fun hoy(): LocalDate = instante.atZone(zona).toLocalDate()

    override fun zona(): ZoneId = zona

    override fun tiempoDesdeArranque(): Duration = Duration.ZERO

    override fun marcaDeArranque(): Long = 1
}

/** Entrega 1, 2, 3… como UUID, para que las pruebas sean repetibles. */
class GeneradorIdSecuencial : GeneradorId {
    private var ultimo = 0L

    override fun nuevo(): UUID = UUID(0, ++ultimo)
}
