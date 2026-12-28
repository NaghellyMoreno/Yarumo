package com.naghellymoreno.yarumo.domain.seguridad

import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class PoliticaBloqueoTest {
    private val reloj = RelojFalso()
    private val politica = PoliticaBloqueo(reloj)

    @ParameterizedTest
    @EnumSource(TiempoBloqueo::class)
    fun `siempre bloquea en el arranque en frío`(tiempo: TiempoBloqueo) {
        assertTrue(politica.debeBloquear(null, tiempo))
    }

    @ParameterizedTest
    @EnumSource(TiempoBloqueo::class, names = ["INMEDIATO"], mode = EnumSource.Mode.EXCLUDE)
    fun `bloquea al cumplirse el tiempo y no antes`(tiempo: TiempoBloqueo) {
        val salida = reloj.tiempoDesdeArranque()
        reloj.avanzar(tiempo.duracion - 1.seconds)
        assertFalse(politica.debeBloquear(salida, tiempo))
        reloj.avanzar(1.seconds)
        assertTrue(politica.debeBloquear(salida, tiempo))
    }

    @Test
    fun `inmediato bloquea sin esperar`() {
        assertTrue(politica.debeBloquear(reloj.tiempoDesdeArranque(), TiempoBloqueo.INMEDIATO))
    }

    @Test
    fun `atrasar la hora del celular no evita el bloqueo`() {
        val salida = reloj.tiempoDesdeArranque()
        reloj.avanzar(TiempoBloqueo.CINCO_MINUTOS.duracion)
        reloj.cambiarHora((-1).hours)
        assertTrue(politica.debeBloquear(salida, TiempoBloqueo.CINCO_MINUTOS))
    }

    @Test
    fun `las opciones son inmediato, 1, 5 y 15 minutos, y 5 por defecto`() {
        assertEquals(listOf(0L, 1L, 5L, 15L), TiempoBloqueo.entries.map { it.duracion.inWholeMinutes })
        assertEquals(TiempoBloqueo.CINCO_MINUTOS, EstadoSeguridad().tiempoBloqueo)
    }
}
