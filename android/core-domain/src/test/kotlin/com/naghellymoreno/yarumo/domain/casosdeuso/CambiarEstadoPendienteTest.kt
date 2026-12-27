package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CambiarEstadoPendienteTest {
    private val pendientes = RepositorioPendientesEnMemoria()
    private val cambiar = CambiarEstadoPendiente(pendientes)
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
    fun `falla si el pendiente no existe`() = runTest {
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.PENDIENTE),
            cambiar(ADMINISTRADOR, pendiente.id, EstadoPendiente.REALIZADO),
        )
    }
}
