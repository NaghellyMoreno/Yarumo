package com.naghellymoreno.yarumo.domain.modelo

import java.time.Instant
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RecordatorioTest {
    private val bogota = ZoneId.of("America/Bogota")
    private val cita = Instant.parse("2026-06-20T20:00:00Z") // 3:00 p. m. en Bogotá

    private fun momento(antelacion: Antelacion, todoElDia: Boolean) = antelacion.momento(cita, todoElDia, bogota)

    private fun elegibles(ahora: String, todoElDia: Boolean = false, activas: Set<Antelacion> = emptySet()) =
        antelacionesElegibles(cita, todoElDia, activas, Instant.parse(ahora), bogota)

    @Test
    fun `con hora avisa un dia antes, dos horas antes y a la hora`() {
        assertEquals(Instant.parse("2026-06-19T20:00:00Z"), momento(Antelacion.UN_DIA_ANTES, false))
        assertEquals(Instant.parse("2026-06-20T18:00:00Z"), momento(Antelacion.DOS_HORAS_ANTES, false))
        assertEquals(cita, momento(Antelacion.A_LA_HORA, false))
    }

    @Test
    fun `todo el dia avisa a las 18 del dia anterior y a las 7 del dia`() {
        assertEquals(Instant.parse("2026-06-19T23:00:00Z"), momento(Antelacion.UN_DIA_ANTES, true))
        assertNull(momento(Antelacion.DOS_HORAS_ANTES, true))
        assertEquals(Instant.parse("2026-06-20T12:00:00Z"), momento(Antelacion.A_LA_HORA, true))
    }

    @Test
    fun `ofrece solo lo que aun no ha pasado`() {
        val previas = listOf(Antelacion.UN_DIA_ANTES, Antelacion.DOS_HORAS_ANTES)
        assertEquals(previas, elegibles("2026-06-19T19:59:00Z"))
        assertEquals(listOf(Antelacion.DOS_HORAS_ANTES), elegibles("2026-06-19T20:00:00Z"))
        assertEquals(listOf(Antelacion.A_LA_HORA), elegibles("2026-06-20T19:57:00Z"))
        assertEquals(emptyList<Antelacion>(), elegibles("2026-06-20T20:00:00Z"))
        assertEquals(listOf(Antelacion.UN_DIA_ANTES), elegibles("2026-06-19T22:59:00Z", todoElDia = true))
        assertEquals(listOf(Antelacion.A_LA_HORA), elegibles("2026-06-19T23:00:00Z", todoElDia = true))
    }

    @Test
    fun `muestra a la hora si es lo unico activo, para poder quitarlo`() {
        assertEquals(Antelacion.entries, elegibles("2026-06-10T12:00:00Z", activas = setOf(Antelacion.A_LA_HORA)))
        // El de un día antes ya sonó: queda solo el de la hora.
        assertEquals(
            listOf(Antelacion.DOS_HORAS_ANTES, Antelacion.A_LA_HORA),
            elegibles("2026-06-20T12:00:00Z", activas = setOf(Antelacion.UN_DIA_ANTES, Antelacion.A_LA_HORA)),
        )
    }

    @Test
    fun `el dia se conserva en otros paises de America y Europa`() {
        val dia = cita.atZone(bogota).toLocalDate()
        val guardado = dia.comoTodoElDia(bogota)
        listOf("America/Bogota", "America/Los_Angeles", "Europe/Madrid").forEach {
            assertEquals(dia, guardado.atZone(ZoneId.of(it)).toLocalDate(), it)
        }
    }
}
