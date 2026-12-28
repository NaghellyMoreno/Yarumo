package com.naghellymoreno.yarumo.data.seguridad

import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CalibradorIteracionesTest {

    private fun conMuestrasDe(tiempos: List<Duration>): Int {
        val pendientes = ArrayDeque(tiempos)
        return CalibradorIteraciones { pendientes.removeFirst() }.calibrar()
    }

    @Test
    fun `apunta a 300 ms con la medida más rápida y descarta la primera`() {
        // 20.000 iteraciones en 40 ms equivalen a 150.000 en 300 ms.
        assertEquals(150_000, conMuestrasDe(listOf(1, 60, 40, 55).map { it.milliseconds }))
    }

    @Test
    fun `respeta el mínimo en un celular muy lento`() {
        assertEquals(CalibradorIteraciones.MINIMO, conMuestrasDe(List(4) { 1.seconds }))
    }

    @Test
    fun `respeta el máximo en un equipo muy rápido`() {
        assertEquals(CalibradorIteraciones.MAXIMO, conMuestrasDe(List(4) { 1.microseconds }))
        assertEquals(CalibradorIteraciones.MAXIMO, CalibradorIteraciones { Duration.ZERO }.calibrar())
    }
}
