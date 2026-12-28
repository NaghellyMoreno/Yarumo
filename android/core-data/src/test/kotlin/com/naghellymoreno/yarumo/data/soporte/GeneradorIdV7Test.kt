package com.naghellymoreno.yarumo.data.soporte

import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.time.Duration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GeneradorIdV7Test {
    private class RelojManual(var instante: Instant) : Reloj {
        override fun ahora(): Instant = instante
        override fun hoy(): LocalDate = error("No se usa")
        override fun tiempoDesdeArranque(): Duration = error("No se usa")
        override fun marcaDeArranque(): Long = error("No se usa")
    }

    private val inicio = Instant.parse("2026-06-15T15:00:00.123Z")
    private val reloj = RelojManual(inicio)
    private val generador = GeneradorIdV7(reloj)

    private fun UUID.milisegundos() = mostSignificantBits ushr 16

    @Test
    fun `cumple el formato de la version 7`() {
        repeat(1_000) {
            val id = generador.nuevo()
            assertEquals(7, id.version())
            assertEquals(2, id.variant())
            assertEquals(id, UUID.fromString(id.toString()))
        }
    }

    @Test
    fun `empieza por la hora en milisegundos`() {
        assertEquals(inicio.toEpochMilli(), generador.nuevo().milisegundos())
    }

    /** 10 000 ids superan los 4096 valores del contador, así que también prueba su desborde. */
    @Test
    fun `conserva el orden dentro del mismo milisegundo`() {
        comprobarOrden(List(10_000) { generador.nuevo() })
    }

    @Test
    fun `conserva el orden cuando el reloj avanza o retrocede`() {
        val ids = listOf(0L, 1L, 5L, -60_000L, -59_999L, 6L, 7L).map { desfase ->
            reloj.instante = inicio.plusMillis(desfase)
            generador.nuevo()
        }
        comprobarOrden(ids)
        assertEquals(inicio.toEpochMilli() + 7, ids.last().milisegundos())
    }

    @Test
    fun `no repite ids entre hilos`() {
        val ids = java.util.concurrent.ConcurrentHashMap.newKeySet<UUID>()
        List(4) { Thread { repeat(5_000) { ids += generador.nuevo() } } }
            .onEach(Thread::start)
            .forEach(Thread::join)
        assertEquals(20_000, ids.size)
    }

    /** Se compara el texto porque así se guardan y se ordenan en la base. */
    private fun comprobarOrden(ids: List<UUID>) {
        assertTrue(ids.zipWithNext().all { (anterior, siguiente) -> anterior.toString() < siguiente.toString() })
    }
}
