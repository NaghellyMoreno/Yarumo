package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioFiliacionesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EditarPersonaTest {
    private val hoy = RelojFijo().hoy()
    private val personas = RepositorioPersonasEnMemoria()
    private val filiaciones = RepositorioFiliacionesEnMemoria(personas)
    private val editar = EditarPersona(personas, filiaciones, RelojFijo())
    private val hijo = personaFicticia(1, fechaNacimiento = LocalDate.of(1980, 5, 10), esPaciente = true)
    private val madre = personaFicticia(2, fechaNacimiento = LocalDate.of(1950, 1, 1))

    private fun Persona.datos() = EditarPersona.Datos(
        nombres, apellidos, sexo, fechaNacimiento, fallecido, fechaFallecimiento, notas,
    )

    private suspend fun prepararFamilia() {
        personas.guardar(hijo)
        personas.guardar(madre)
        VincularProgenitor(personas, filiaciones, GeneradorIdSecuencial())(
            ADMINISTRADOR, hijo.id, madre.id, TipoFiliacion.BIOLOGICA,
        ).valorExitoso()
    }

    private suspend fun assertRechaza(
        error: ErrorDominio,
        persona: Persona,
        datos: EditarPersona.Datos,
        actor: Actor = ADMINISTRADOR,
    ) {
        assertFallo(error, editar(actor, persona.id, datos))
        assertEquals(setOf(hijo, madre), personas.todas.toSet(), "No debe cambiar nada si falla")
    }

    @Test
    fun `cambia los datos y conserva que es paciente`() = runTest {
        prepararFamilia()
        val datos = EditarPersona.Datos(
            nombres = " Luz ",
            apellidos = " Inventada ",
            sexo = Sexo.FEMENINO,
            fechaNacimiento = LocalDate.of(1981, 5, 10),
            fallecido = true,
            fechaFallecimiento = hoy,
            notas = "Nota ficticia",
        )
        val editada = editar(COLABORADOR, hijo.id, datos).valorExitoso()

        val esperada = hijo.copy(
            nombres = "Luz",
            apellidos = "Inventada",
            sexo = Sexo.FEMENINO,
            fechaNacimiento = LocalDate.of(1981, 5, 10),
            fallecido = true,
            fechaFallecimiento = hoy,
            notas = "Nota ficticia",
        )
        assertEquals(esperada, editada)
        assertEquals(setOf(esperada, madre), personas.todas.toSet())
    }

    @Test
    fun `un lector no puede editar`() = runTest {
        prepararFamilia()
        assertRechaza(ErrorDominio.SinPermiso, hijo, hijo.datos().copy(nombres = "Otro"), LECTOR)
    }

    @Test
    fun `aplica las mismas validaciones que al crear`() = runTest {
        prepararFamilia()
        assertRechaza(ErrorDominio.CampoObligatorio(Campo.NOMBRES), hijo, hijo.datos().copy(nombres = " "))
        assertRechaza(
            ErrorDominio.FechaFutura(Campo.FECHA_NACIMIENTO),
            hijo,
            hijo.datos().copy(fechaNacimiento = hoy.plusDays(1)),
        )
    }

    @Test
    fun `rechaza a quien no existe`() = runTest {
        prepararFamilia()
        val otra = personaFicticia(3)
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.PERSONA), otra, otra.datos())
    }

    @Test
    fun `el hijo no puede quedar mayor que su progenitor`() = runTest {
        prepararFamilia()
        assertRechaza(
            ErrorDominio.ProgenitorNoEsMayor,
            hijo,
            hijo.datos().copy(fechaNacimiento = LocalDate.of(1949, 1, 1)),
        )
    }

    @Test
    fun `el progenitor no puede quedar de la misma edad que su hijo`() = runTest {
        prepararFamilia()
        assertRechaza(
            ErrorDominio.ProgenitorNoEsMayor,
            madre,
            madre.datos().copy(fechaNacimiento = hijo.fechaNacimiento),
        )
    }

    @Test
    fun `permite quitar la fecha de nacimiento`() = runTest {
        prepararFamilia()
        assertEquals(null, editar(ADMINISTRADOR, madre.id, madre.datos().copy(fechaNacimiento = null)).valorExitoso().fechaNacimiento)
    }
}
