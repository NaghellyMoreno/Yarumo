package com.naghellymoreno.yarumo.feature.recordatorios

import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import java.time.Instant
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AtenderRecordatoriosTest {
    private val reloj = RelojFalso()
    private val entorno = EntornoRecordatorios(reloj = reloj)
    private var desbloqueado = false
    private var guardada: Instant? = null
    private val programadas = mutableListOf<Instant>()
    private var genericoVisible = false
    private var vecesBase = 0

    private val atender = AtenderRecordatorios(
        { desbloqueado },
        object : ProximoAviso {
            override fun leer() = guardada

            override fun guardar(hora: Instant?) {
                guardada = hora
            }
        },
        { programadas += it },
        object : AvisoGenerico {
            override fun mostrarGenerico() {
                genericoVisible = true
            }

            override fun retirarGenerico() {
                genericoVisible = false
            }
        },
        reloj,
        {
            vecesBase++
            entorno.actualizar
        },
    )

    @Test
    fun `sin desbloquear vuelve a programar el próximo sin abrir la base`() = runTest {
        val hora = reloj.ahora().plusSeconds(180)
        guardada = hora
        atender()
        assertEquals(listOf(hora), programadas)
        assertEquals(hora, guardada)
        assertEquals(false to 0, genericoVisible to vecesBase)
    }

    @Test
    fun `sin desbloquear avisa sin detalles, una sola vez`() = runTest {
        guardada = reloj.ahora()
        atender()
        assertTrue(genericoVisible)
        assertNull(guardada)
        genericoVisible = false
        atender()
        assertEquals(false to 0, genericoVisible to vecesBase)
    }

    @Test
    fun `sin desbloquear y sin recordatorios no hace nada`() = runTest {
        atender()
        assertEquals(false to emptyList<Instant>(), genericoVisible to programadas)
    }

    @Test
    fun `al desbloquear cambia el aviso genérico por el del pendiente`() = runTest {
        val cita = pendienteFicticio(20, personaFicticia(1).id, reloj.ahora().plusSeconds(3 * 3600))
        entorno.pendientes.guardar(cita)
        entorno.cambiar(LECTOR, cita.id, setOf(Antelacion.DOS_HORAS_ANTES))
        reloj.avanzar(1.hours)
        genericoVisible = true
        desbloqueado = true
        atender()
        assertEquals(listOf(cita.id), entorno.avisos.mostrados.map { it.pendienteId })
        assertEquals(cita.fechaHora, entorno.alarma.hora)
        assertEquals(false, genericoVisible)
    }
}
