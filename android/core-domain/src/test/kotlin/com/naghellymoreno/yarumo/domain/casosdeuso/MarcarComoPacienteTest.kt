package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAccesosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarcarComoPacienteTest {
    private val accesos = RepositorioAccesosEnMemoria()
    private val personas = RepositorioPersonasEnMemoria(accesos)
    private val marcar = MarcarComoPaciente(personas, GeneradorIdSecuencial())
    private val persona = personaFicticia(1)

    @Test
    fun `marca al paciente y crea el acceso de administrador`() = runTest {
        personas.guardar(persona)
        val paciente = marcar(ADMINISTRADOR, persona.id).valorExitoso()

        assertEquals(persona.copy(esPaciente = true), paciente)
        assertEquals(listOf(paciente), personas.todas)
        val acceso = accesos.todos.single()
        assertEquals(persona.id, acceso.pacienteId)
        assertEquals(ADMINISTRADOR.usuarioId, acceso.usuarioId)
        assertEquals(Rol.ADMINISTRADOR, acceso.rol)
        assertEquals(EstadoAcceso.ACTIVO, acceso.estado)
    }

    @Test
    fun `solo un administrador puede marcar`() = runTest {
        personas.guardar(persona)
        assertFallo(ErrorDominio.SinPermiso, marcar(COLABORADOR, persona.id))
        assertFallo(ErrorDominio.SinPermiso, marcar(LECTOR, persona.id))
        assertEquals(listOf(persona), personas.todas)
        assertTrue(accesos.todos.isEmpty())
    }

    @Test
    fun `falla si la persona no existe`() = runTest {
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PERSONA), marcar(ADMINISTRADOR, persona.id))
    }

    @Test
    fun `falla si ya es paciente y no crea otro acceso`() = runTest {
        personas.guardar(persona.copy(esPaciente = true))
        assertFallo(ErrorDominio.YaEsPaciente, marcar(ADMINISTRADOR, persona.id))
        assertTrue(accesos.todos.isEmpty())
    }
}
