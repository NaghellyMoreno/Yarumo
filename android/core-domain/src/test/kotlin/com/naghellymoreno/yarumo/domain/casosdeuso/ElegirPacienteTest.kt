package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSesionEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ElegirPacienteTest {
    private val almacen = AlmacenSesionEnMemoria(SesionLocal(ADMINISTRADOR.usuarioId, GRUPO.id))
    private val personas = RepositorioPersonasEnMemoria()
    private val elegir = ElegirPaciente(almacen, personas)

    @Test
    fun `recuerda el paciente`() = runTest {
        val paciente = personaFicticia(1, esPaciente = true)
        personas.guardar(paciente)
        elegir(paciente.id).valorExitoso()
        assertEquals(paciente.id, almacen.sesion.value?.ultimoPacienteId)
    }

    @Test
    fun `rechaza a un pariente y a quien no existe`() = runTest {
        val pariente = personaFicticia(1)
        personas.guardar(pariente)
        assertFallo(ErrorDominio.NoEsPaciente, elegir(pariente.id))
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PERSONA), elegir(personaFicticia(2).id))
        assertNull(almacen.sesion.value?.ultimoPacienteId)
    }
}
