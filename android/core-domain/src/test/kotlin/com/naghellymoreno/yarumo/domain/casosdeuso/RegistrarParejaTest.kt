package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioFiliacionesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RegistrarParejaTest {
    private val hoy = RelojFijo().hoy()
    private val personas = RepositorioPersonasEnMemoria()
    private val filiaciones = RepositorioFiliacionesEnMemoria(personas)
    private val registrar = RegistrarPareja(personas, filiaciones, GeneradorIdSecuencial(), RelojFijo())
    private val ana = personaFicticia(1)
    private val beto = personaFicticia(2)

    private suspend fun guardar(vararg lista: Persona) = lista.forEach { personas.guardar(it) }

    @Test
    fun `registra una pareja`() = runTest {
        guardar(ana, beto)
        val desde = LocalDate.of(2000, 1, 1)
        val pareja = registrar(COLABORADOR, ana.id, beto.id, desde).valorExitoso()

        assertTrue(pareja.une(beto.id, ana.id))
        assertEquals(desde, pareja.desde)
        assertEquals(listOf(pareja), filiaciones.todasLasParejas)
    }

    @Test
    fun `un lector no puede registrar`() = runTest {
        guardar(ana, beto)
        assertFallo(ErrorDominio.SinPermiso, registrar(LECTOR, ana.id, beto.id))
        assertTrue(filiaciones.todasLasParejas.isEmpty())
    }

    @Test
    fun `deben ser personas distintas`() = runTest {
        guardar(ana)
        assertFallo(ErrorDominio.MismaPersona, registrar(ADMINISTRADOR, ana.id, ana.id))
    }

    @Test
    fun `ambas personas deben existir`() = runTest {
        guardar(ana)
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PERSONA), registrar(ADMINISTRADOR, ana.id, beto.id))
    }

    @Test
    fun `deben ser del mismo grupo`() = runTest {
        val ajena = personaFicticia(9, grupoId = OTRO_GRUPO.id)
        guardar(ana, ajena)
        assertFallo(ErrorDominio.GruposDistintos, registrar(ADMINISTRADOR, ana.id, ajena.id))
    }

    @Test
    fun `el fin no puede ser anterior al inicio`() = runTest {
        guardar(ana, beto)
        assertFallo(
            ErrorDominio.FinAntesDeInicio,
            registrar(ADMINISTRADOR, ana.id, beto.id, desde = hoy, hasta = hoy.minusDays(1)),
        )
    }

    @Test
    fun `no repite una pareja vigente en ningun orden`() = runTest {
        guardar(ana, beto)
        registrar(ADMINISTRADOR, ana.id, beto.id).valorExitoso()
        assertFallo(ErrorDominio.ParejaVigenteRepetida, registrar(ADMINISTRADOR, ana.id, beto.id))
        assertFallo(ErrorDominio.ParejaVigenteRepetida, registrar(ADMINISTRADOR, beto.id, ana.id))
        assertEquals(1, filiaciones.todasLasParejas.size)
    }

    @Test
    fun `permite volver a registrar una pareja que termino`() = runTest {
        guardar(ana, beto)
        registrar(ADMINISTRADOR, ana.id, beto.id, hasta = hoy.minusDays(1)).valorExitoso()
        registrar(ADMINISTRADOR, ana.id, beto.id, desde = hoy).valorExitoso()
        assertEquals(2, filiaciones.todasLasParejas.size)
    }
}
