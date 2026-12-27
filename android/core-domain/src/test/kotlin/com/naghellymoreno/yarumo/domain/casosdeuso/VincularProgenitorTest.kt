package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RepositorioFiliacionesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion.ADOPTIVA
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion.BIOLOGICA
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VincularProgenitorTest {
    private val personas = RepositorioPersonasEnMemoria()
    private val filiaciones = RepositorioFiliacionesEnMemoria(personas)
    private val vincular = VincularProgenitor(personas, filiaciones, GeneradorIdSecuencial())
    private val ana = personaFicticia(1)
    private val beto = personaFicticia(2)
    private val carla = personaFicticia(3)
    private val dario = personaFicticia(4)

    private suspend fun guardar(vararg lista: Persona) = lista.forEach { personas.guardar(it) }

    private suspend fun intentar(hijo: Persona, progenitor: Persona, tipo: TipoFiliacion = BIOLOGICA) =
        vincular(ADMINISTRADOR, hijo.id, progenitor.id, tipo)

    @Test
    fun `vincula un progenitor`() = runTest {
        guardar(ana, beto)
        val filiacion = vincular(COLABORADOR, ana.id, beto.id, BIOLOGICA).valorExitoso()

        assertEquals(ana.id, filiacion.hijoId)
        assertEquals(beto.id, filiacion.progenitorId)
        assertEquals(BIOLOGICA, filiacion.tipo)
        assertEquals(listOf(filiacion), filiaciones.todas)
    }

    @Test
    fun `un lector no puede vincular`() = runTest {
        guardar(ana, beto)
        assertFallo(ErrorDominio.SinPermiso, vincular(LECTOR, ana.id, beto.id, BIOLOGICA))
        assertTrue(filiaciones.todas.isEmpty())
    }

    @Test
    fun `nadie es su propio progenitor`() = runTest {
        guardar(ana)
        assertFallo(ErrorDominio.MismaPersona, intentar(ana, ana))
    }

    @Test
    fun `ambas personas deben existir`() = runTest {
        guardar(ana)
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PERSONA), intentar(ana, beto))
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PERSONA), intentar(beto, ana))
    }

    @Test
    fun `deben ser del mismo grupo`() = runTest {
        val ajena = personaFicticia(9, grupoId = OTRO_GRUPO.id)
        guardar(ana, ajena)
        assertFallo(ErrorDominio.GruposDistintos, intentar(ana, ajena))
    }

    @Test
    fun `no repite un vinculo aunque cambie el tipo`() = runTest {
        guardar(ana, beto)
        intentar(ana, beto, BIOLOGICA).valorExitoso()
        assertFallo(ErrorDominio.FiliacionRepetida, intentar(ana, beto, ADOPTIVA))
        assertEquals(1, filiaciones.todas.size)
    }

    @Test
    fun `admite maximo dos progenitores biologicos`() = runTest {
        guardar(ana, beto, carla, dario)
        intentar(ana, beto).valorExitoso()
        intentar(ana, carla).valorExitoso()
        assertFallo(ErrorDominio.MaximoProgenitoresBiologicos, intentar(ana, dario))
        assertEquals(2, filiaciones.todas.size)
    }

    @Test
    fun `los adoptivos no cuentan para el maximo`() = runTest {
        guardar(ana, beto, carla, dario)
        intentar(ana, beto, ADOPTIVA).valorExitoso()
        intentar(ana, carla).valorExitoso()
        intentar(ana, dario).valorExitoso()
        assertEquals(3, filiaciones.todas.size)
    }

    @Test
    fun `rechaza un ciclo directo`() = runTest {
        guardar(ana, beto)
        intentar(ana, beto).valorExitoso()
        assertFallo(ErrorDominio.CicloEnFiliacion, intentar(beto, ana))
    }

    @Test
    fun `rechaza un ciclo de varias generaciones aunque incluya adopciones`() = runTest {
        guardar(ana, beto, carla)
        intentar(ana, beto).valorExitoso()
        intentar(beto, carla, ADOPTIVA).valorExitoso()
        assertFallo(ErrorDominio.CicloEnFiliacion, intentar(carla, ana))
    }

    @Test
    fun `dos hermanos pueden compartir progenitor`() = runTest {
        guardar(ana, beto, carla)
        intentar(ana, carla).valorExitoso()
        intentar(beto, carla).valorExitoso()
        assertEquals(2, filiaciones.todas.size)
    }

    @Test
    fun `el progenitor debe haber nacido antes`() = runTest {
        val nacimiento = LocalDate.of(1980, 5, 10)
        val hijo = personaFicticia(5, fechaNacimiento = nacimiento)
        val mismaFecha = personaFicticia(6, fechaNacimiento = nacimiento)
        val menor = personaFicticia(7, fechaNacimiento = nacimiento.plusDays(1))
        val mayor = personaFicticia(8, fechaNacimiento = nacimiento.minusYears(25))
        guardar(hijo, mismaFecha, menor, mayor)

        assertFallo(ErrorDominio.ProgenitorNoEsMayor, intentar(hijo, mismaFecha))
        assertFallo(ErrorDominio.ProgenitorNoEsMayor, intentar(hijo, menor))
        intentar(hijo, mayor).valorExitoso()
    }

    @Test
    fun `si falta una fecha no compara edades`() = runTest {
        val conFecha = personaFicticia(5, fechaNacimiento = LocalDate.of(1980, 5, 10))
        guardar(ana, conFecha)
        intentar(ana, conFecha).valorExitoso()
    }
}
