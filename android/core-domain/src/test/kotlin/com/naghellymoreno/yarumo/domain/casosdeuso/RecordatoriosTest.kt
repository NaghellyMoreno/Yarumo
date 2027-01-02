package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AvisosFalsos.Mostrado
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.Instant
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** El ciclo completo: activar, sonar, reiniciar y cambiar la hora. */
class RecordatoriosTest {
    private val reloj = RelojFalso()
    private val entorno = EntornoRecordatorios(reloj = reloj)
    private val inicio = reloj.ahora()
    private val fecha = inicio.plus(3.days.toJavaDuration())
    private val pendiente = pendienteFicticio(1, personaFicticia(1).id, fecha)
    private val dosAvisos = setOf(Antelacion.UN_DIA_ANTES, Antelacion.DOS_HORAS_ANTES)

    private suspend fun activar(antelaciones: Set<Antelacion> = dosAvisos) {
        entorno.pendientes.guardar(pendiente)
        entorno.cambiar(ADMINISTRADOR, pendiente.id, antelaciones).valorExitoso()
    }

    @Test
    fun `cualquier rol puede activar y quitar recordatorios, tambien un lector`() = runTest {
        entorno.pendientes.guardar(pendiente)
        for (actor in listOf(LECTOR, COLABORADOR, ADMINISTRADOR)) {
            val activos = entorno.cambiar(actor, pendiente.id, dosAvisos).valorExitoso()
            assertEquals(dosAvisos + Antelacion.A_LA_HORA, activos.antelaciones)
            assertEquals(fecha.minus(1.days.toJavaDuration()), entorno.alarma.hora)

            assertTrue(entorno.cambiar(actor, pendiente.id, emptySet()).valorExitoso().antelaciones.isEmpty())
            assertNull(entorno.alarma.hora)
        }
        assertEquals(listOf(pendiente), entorno.pendientes.todos, "Los recordatorios no cambian el pendiente")
    }

    @Test
    fun `exige que el pendiente exista y tenga fecha`() = runTest {
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PENDIENTE), entorno.cambiar(LECTOR, pendiente.id, dosAvisos))
        entorno.pendientes.guardar(pendiente.copy(fechaHora = null))
        assertFallo(
            ErrorDominio.CampoObligatorio(Campo.FECHA_PENDIENTE),
            entorno.cambiar(LECTOR, pendiente.id, dosAvisos),
        )
    }

    @Test
    fun `avisa una vez en cada momento y deja programado el siguiente`() = runTest {
        activar()
        reloj.avanzar(2.days)
        repeat(2) { entorno.actualizar() }
        assertEquals(listOf(Mostrado(pendiente.id, yaEsHora = false)), entorno.avisos.mostrados)
        assertEquals(fecha.minus(2.hours.toJavaDuration()), entorno.alarma.hora)

        reloj.avanzar(22.hours)
        entorno.actualizar()
        assertEquals(fecha, entorno.alarma.hora)

        reloj.avanzar(2.hours)
        repeat(2) { entorno.actualizar() }
        assertEquals(listOf(false, false, true), entorno.avisos.mostrados.map { it.yaEsHora })
        assertNull(entorno.alarma.hora)
    }

    @Test
    fun `si el celular estuvo apagado junta lo perdido en un solo aviso`() = runTest {
        activar()
        reloj.avanzar(4.days)
        entorno.actualizar()
        assertEquals(listOf(Mostrado(pendiente.id, yaEsHora = true)), entorno.avisos.mostrados)
    }

    @Test
    fun `no avisa lo que ya habia pasado al activar`() = runTest {
        reloj.avanzar(3.days - 3.minutes)
        activar(setOf(Antelacion.A_LA_HORA))
        assertTrue(entorno.avisos.mostrados.isEmpty())
        assertEquals(fecha, entorno.alarma.hora)
    }

    @Test
    fun `si se adelanta la hora por error y se corrige, los avisos vuelven a programarse`() = runTest {
        activar()
        reloj.cambiarHora(30.days)
        entorno.actualizar()
        assertNull(entorno.alarma.hora)

        reloj.cambiarHora(-30.days)
        entorno.actualizar()
        assertEquals(fecha.minus(1.days.toJavaDuration()), entorno.alarma.hora)
        val antes = entorno.avisos.mostrados.size
        reloj.avanzar(2.days)
        entorno.actualizar()
        assertEquals(antes + 1, entorno.avisos.mostrados.size)
    }

    @Test
    fun `programa el mas cercano entre todos los pacientes`() = runTest {
        activar()
        val otro = pendienteFicticio(2, personaFicticia(2).id, inicio.plus(5.hours.toJavaDuration()))
        entorno.pendientes.guardar(otro)
        entorno.cambiar(LECTOR, otro.id, setOf(Antelacion.DOS_HORAS_ANTES)).valorExitoso()
        assertEquals(inicio.plus(3.hours.toJavaDuration()), entorno.alarma.hora)
    }

    @Test
    fun `todo el dia avisa a las 18 y a las 7`() = runTest {
        entorno.pendientes.guardar(pendiente.copy(todoElDia = true))
        entorno.cambiar(LECTOR, pendiente.id, setOf(Antelacion.UN_DIA_ANTES)).valorExitoso()
        assertEquals(Instant.parse("2026-06-17T18:00:00Z"), entorno.alarma.hora)
        reloj.avanzar(2.days + 3.hours)
        entorno.actualizar()
        assertEquals(Instant.parse("2026-06-18T07:00:00Z"), entorno.alarma.hora)
        assertEquals(1, entorno.avisos.mostrados.size)
    }

    @Test
    fun `quitar los recordatorios queda guardado`() = runTest {
        activar(emptySet())
        assertEquals(emptySet<Antelacion>(), entorno.repositorio.observar(pendiente.id).first()?.antelaciones)
    }
}
