package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ObtenerProximosPendientesTest {
    private val ahora = RelojFijo().ahora()
    private val pendientes = RepositorioPendientesEnMemoria()
    private val obtener = ObtenerProximosPendientes(pendientes, RelojFijo())
    private val pacienteId = personaFicticia(1).id

    private fun enHoras(numero: Long, horas: Long) =
        pendienteFicticio(numero, pacienteId, ahora.plus(Duration.ofHours(horas)))

    private suspend fun guardar(vararg lista: Pendiente) = lista.forEach { pendientes.guardar(it) }

    @Test
    fun `ordena por fecha e incluye el que empieza ahora`() = runTest {
        val lejano = enHoras(1, 48)
        val actual = enHoras(2, 0)
        val cercano = enHoras(3, 1)
        guardar(lejano, actual, cercano)
        assertEquals(listOf(actual, cercano, lejano), obtener(pacienteId).first())
    }

    @Test
    fun `uno de todo el dia cuenta hasta que termina el dia`() = runTest {
        // Son las 10:00 en Bogotá.
        val deHoy = enHoras(1, -3).copy(todoElDia = true)
        guardar(enHoras(2, 1), deHoy, enHoras(3, -24).copy(todoElDia = true))
        assertEquals(listOf(deHoy, enHoras(2, 1)), obtener(pacienteId).first())
    }

    @Test
    fun `omite vencidos y sin fecha`() = runTest {
        guardar(enHoras(1, -1), pendienteFicticio(2, pacienteId))
        assertTrue(obtener(pacienteId).first().isEmpty())
    }

    @Test
    fun `omite realizados y cancelados`() = runTest {
        guardar(
            enHoras(1, 1).copy(estado = EstadoPendiente.REALIZADO),
            enHoras(2, 1).copy(estado = EstadoPendiente.CANCELADO),
        )
        assertTrue(obtener(pacienteId).first().isEmpty())
    }

    @Test
    fun `omite los de otro paciente`() = runTest {
        guardar(enHoras(1, 1).copy(pacienteId = personaFicticia(2).id))
        assertTrue(obtener(pacienteId).first().isEmpty())
    }

    @Test
    fun `respeta el limite y conserva los mas cercanos`() = runTest {
        val primero = enHoras(1, 1)
        val segundo = enHoras(2, 2)
        guardar(enHoras(3, 3), segundo, primero)
        assertEquals(listOf(primero, segundo), obtener(pacienteId, limite = 2).first())
    }
}
