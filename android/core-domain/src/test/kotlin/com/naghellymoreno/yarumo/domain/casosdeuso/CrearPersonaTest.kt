package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrearPersonaTest {
    private val hoy = RelojFijo().hoy()
    private val personas = RepositorioPersonasEnMemoria()
    private val crear = CrearPersona(personas, GeneradorIdSecuencial(), RelojFijo())
    private val datos = CrearPersona.Datos(GRUPO.id, nombres = "Ana")

    private suspend fun assertRechaza(
        error: ErrorDominio,
        datos: CrearPersona.Datos,
        actor: Actor = ADMINISTRADOR,
    ) {
        personas.guardarGrupo(GRUPO)
        assertFallo(error, crear(actor, datos))
        assertTrue(personas.todas.isEmpty(), "No debe guardar nada si falla")
    }

    @Test
    fun `crea un pariente y limpia los espacios`() = runTest {
        personas.guardarGrupo(GRUPO)
        val persona = crear(COLABORADOR, datos.copy(nombres = " Ana ", apellidos = " Ficticia ")).valorExitoso()

        assertEquals("Ana", persona.nombres)
        assertEquals("Ficticia", persona.apellidos)
        assertFalse(persona.esPaciente)
        assertEquals(listOf(persona), personas.todas)
    }

    @Test
    fun `acepta nacer y fallecer hoy`() = runTest {
        personas.guardarGrupo(GRUPO)
        crear(
            ADMINISTRADOR,
            datos.copy(fechaNacimiento = hoy, fallecido = true, fechaFallecimiento = hoy),
        ).valorExitoso()
    }

    @Test
    fun `acepta fallecido sin fecha conocida`() = runTest {
        personas.guardarGrupo(GRUPO)
        assertTrue(crear(ADMINISTRADOR, datos.copy(fallecido = true)).valorExitoso().fallecido)
    }

    @Test
    fun `un lector no puede crear`() = runTest {
        assertRechaza(ErrorDominio.SinPermiso, datos, LECTOR)
    }

    @Test
    fun `exige nombres`() = runTest {
        assertRechaza(ErrorDominio.CampoObligatorio(Campo.NOMBRES), datos.copy(nombres = "  "))
    }

    @Test
    fun `exige que el grupo exista`() = runTest {
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.GRUPO), datos.copy(grupoId = OTRO_GRUPO.id))
    }

    @Test
    fun `rechaza nacimiento futuro`() = runTest {
        assertRechaza(
            ErrorDominio.FechaFutura(Campo.FECHA_NACIMIENTO),
            datos.copy(fechaNacimiento = hoy.plusDays(1)),
        )
    }

    @Test
    fun `rechaza fallecimiento futuro`() = runTest {
        assertRechaza(
            ErrorDominio.FechaFutura(Campo.FECHA_FALLECIMIENTO),
            datos.copy(fallecido = true, fechaFallecimiento = hoy.plusDays(1)),
        )
    }

    @Test
    fun `rechaza fallecimiento anterior al nacimiento`() = runTest {
        assertRechaza(
            ErrorDominio.FallecimientoAntesDeNacimiento,
            datos.copy(
                fechaNacimiento = LocalDate.of(1950, 1, 2),
                fallecido = true,
                fechaFallecimiento = LocalDate.of(1950, 1, 1),
            ),
        )
    }

    @Test
    fun `rechaza fecha de fallecimiento si no esta marcado como fallecido`() = runTest {
        assertRechaza(ErrorDominio.FechaFallecimientoSinFallecido, datos.copy(fechaFallecimiento = hoy))
    }
}
