package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAntecedentesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RegistrarAntecedenteTest {
    private val hoy = RelojFijo().hoy()
    private val personas = RepositorioPersonasEnMemoria()
    private val documentos = RepositorioDocumentosEnMemoria()
    private val antecedentes = RepositorioAntecedentesEnMemoria(personas)
    private val registrar = RegistrarAntecedente(
        antecedentes,
        personas,
        RepositorioEspecialidadesEnMemoria(),
        documentos,
        GeneradorIdSecuencial(),
        RelojFijo(),
    )
    private val pariente = personaFicticia(1)
    private val datos =
        RegistrarAntecedente.Datos(pariente.id, "Infarto", CARDIOLOGIA, FuenteAntecedente.RELATO_FAMILIAR)

    private suspend fun assertRechaza(
        error: ErrorDominio,
        datos: RegistrarAntecedente.Datos,
        actor: Actor = ADMINISTRADOR,
        persona: Persona = pariente,
    ) {
        personas.guardar(persona)
        assertFallo(error, registrar(actor, datos))
        assertTrue(antecedentes.todos.isEmpty(), "No debe guardar nada si falla")
    }

    @Test
    fun `registra el antecedente de un pariente que no es paciente`() = runTest {
        personas.guardar(pariente)
        val antecedente = registrar(COLABORADOR, datos.copy(condicion = " Infarto ", edadDiagnostico = 52))
            .valorExitoso()

        assertEquals("Infarto", antecedente.condicion)
        assertEquals(pariente.id, antecedente.personaId)
        assertEquals(52, antecedente.edadDiagnostico)
        assertEquals(listOf(antecedente), antecedentes.todos)
    }

    @Test
    fun `un lector no puede registrar`() = runTest {
        assertRechaza(ErrorDominio.SinPermiso, datos, LECTOR)
    }

    @Test
    fun `solo un administrador registra privados`() = runTest {
        val privado = datos.copy(privado = true)
        assertRechaza(ErrorDominio.SinPermiso, privado, COLABORADOR)
        assertTrue(registrar(ADMINISTRADOR, privado).valorExitoso().privado)
    }

    @Test
    fun `exige la condicion`() = runTest {
        assertRechaza(ErrorDominio.CampoObligatorio(Campo.CONDICION), datos.copy(condicion = " "))
    }

    @Test
    fun `la persona y la especialidad deben existir`() = runTest {
        assertRechaza(
            ErrorDominio.NoEncontrado(Entidad.PERSONA),
            datos.copy(personaId = personaFicticia(99).id),
        )
        assertRechaza(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            datos.copy(especialidadId = EspecialidadId(uuidFicticio(99))),
        )
    }

    @Test
    fun `rechaza una edad negativa aunque no se conozca el nacimiento`() = runTest {
        assertRechaza(ErrorDominio.EdadDiagnosticoNegativa, datos.copy(edadDiagnostico = -1))
    }

    @Test
    fun `acepta edad cero`() = runTest {
        personas.guardar(personaFicticia(1, fechaNacimiento = hoy))
        assertEquals(0, registrar(ADMINISTRADOR, datos.copy(edadDiagnostico = 0)).valorExitoso().edadDiagnostico)
    }

    @Test
    fun `la edad no supera la edad actual cumplida`() = runTest {
        // Cumple 50 mañana: hoy todavía tiene 49.
        val persona = personaFicticia(1, fechaNacimiento = hoy.plusDays(1).minusYears(50))
        assertRechaza(
            ErrorDominio.EdadDiagnosticoMayorQueEdad,
            datos.copy(edadDiagnostico = 50),
            persona = persona,
        )
        registrar(ADMINISTRADOR, datos.copy(edadDiagnostico = 49)).valorExitoso()
    }

    @Test
    fun `la edad no supera la edad al fallecer`() = runTest {
        val persona = personaFicticia(
            1,
            fechaNacimiento = LocalDate.of(1930, 1, 1),
            fechaFallecimiento = LocalDate.of(1990, 6, 1),
        )
        assertRechaza(
            ErrorDominio.EdadDiagnosticoMayorQueEdad,
            datos.copy(edadDiagnostico = 61),
            persona = persona,
        )
        registrar(ADMINISTRADOR, datos.copy(edadDiagnostico = 60)).valorExitoso()
    }

    @Test
    fun `el documento citado debe existir y ser visible`() = runTest {
        val privado = documentoFicticio(1, personaFicticia(2).id, privado = true)
        val conDocumento = datos.copy(fuente = FuenteAntecedente.DOCUMENTO, documentoId = privado.id)
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO), conDocumento)
        documentos.agregar(privado)
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO), conDocumento, COLABORADOR)
        assertEquals(privado.id, registrar(ADMINISTRADOR, conDocumento).valorExitoso().documentoId)
    }
}
