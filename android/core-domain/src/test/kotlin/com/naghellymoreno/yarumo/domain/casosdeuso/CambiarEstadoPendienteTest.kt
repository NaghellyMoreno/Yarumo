package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CambiarEstadoPendienteTest {
    private val pendientes = RepositorioPendientesEnMemoria()
    private val recordatorios = EntornoRecordatorios(pendientes)
    private val cambiar = CambiarEstadoPendiente(pendientes, recordatorios.actualizar)
    private val pendiente = pendienteFicticio(1, personaFicticia(1).id)

    @Test
    fun `permite cualquier cambio de estado`() = runTest {
        for (inicial in EstadoPendiente.entries) {
            for (nuevo in EstadoPendiente.entries) {
                pendientes.guardar(pendiente.copy(estado = inicial))
                val resultado = cambiar(COLABORADOR, pendiente.id, nuevo).valorExitoso()
                assertEquals(pendiente.copy(estado = nuevo), resultado)
                assertEquals(listOf(resultado), pendientes.todos)
            }
        }
    }

    @Test
    fun `un lector no puede cambiar el estado`() = runTest {
        pendientes.guardar(pendiente)
        assertFallo(ErrorDominio.SinPermiso, cambiar(LECTOR, pendiente.id, EstadoPendiente.REALIZADO))
        assertEquals(listOf(pendiente), pendientes.todos)
    }

    @Test
    fun `al completar o cancelar retira el aviso y cancela la alarma, y al deshacer la programa`() = runTest {
        val fecha = recordatorios.reloj.ahora().plus(Duration.ofDays(3))
        for (estado in listOf(EstadoPendiente.REALIZADO, EstadoPendiente.CANCELADO)) {
            pendientes.guardar(pendiente.copy(fechaHora = fecha))
            recordatorios.cambiar(LECTOR, pendiente.id, setOf(Antelacion.UN_DIA_ANTES)).valorExitoso()
            assertEquals(fecha.minus(Duration.ofDays(1)), recordatorios.alarma.hora)

            cambiar(COLABORADOR, pendiente.id, estado).valorExitoso()
            assertEquals(null, recordatorios.alarma.hora)
            assertEquals(pendiente.id, recordatorios.avisos.retirados.last())

            cambiar(COLABORADOR, pendiente.id, EstadoPendiente.PENDIENTE).valorExitoso()
            assertEquals(fecha.minus(Duration.ofDays(1)), recordatorios.alarma.hora)
        }
    }

    @Test
    fun `falla si el pendiente no existe`() = runTest {
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.PENDIENTE),
            cambiar(ADMINISTRADOR, pendiente.id, EstadoPendiente.REALIZADO),
        )
    }
}
