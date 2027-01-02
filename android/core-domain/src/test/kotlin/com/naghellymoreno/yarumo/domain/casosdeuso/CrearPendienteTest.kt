package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrearPendienteTest {
    private val personas = RepositorioPersonasEnMemoria()
    private val documentos = RepositorioDocumentosEnMemoria()
    private val pendientes = RepositorioPendientesEnMemoria()
    private val crear = CrearPendiente(
        pendientes,
        personas,
        RepositorioEspecialidadesEnMemoria(),
        documentos,
        GeneradorIdSecuencial(),
        RelojFijo(),
    )
    private val paciente = personaFicticia(1, esPaciente = true)
    private val datos = CrearPendiente.Datos(paciente.id, CARDIOLOGIA, TipoPendiente.EXAMEN, "Ecocardiograma")

    private suspend fun assertRechaza(
        error: ErrorDominio,
        datos: CrearPendiente.Datos,
        actor: Actor = ADMINISTRADOR,
    ) {
        personas.guardar(paciente)
        assertFallo(error, crear(actor, datos))
        assertTrue(pendientes.todos.isEmpty(), "No debe guardar nada si falla")
    }

    @Test
    fun `crea un pendiente con su documento de origen`() = runTest {
        personas.guardar(paciente)
        val origen = documentoFicticio(1, paciente.id)
        documentos.agregar(origen)
        val pendiente = crear(COLABORADOR, datos.copy(titulo = " Ecocardiograma ", documentoOrigenId = origen.id))
            .valorExitoso()

        assertEquals(EstadoPendiente.PENDIENTE, pendiente.estado)
        assertEquals("Ecocardiograma", pendiente.titulo)
        assertEquals(origen.id, pendiente.documentoOrigenId)
        assertEquals(listOf(pendiente), pendientes.todos)
    }

    @Test
    fun `la fecha es opcional`() = runTest {
        personas.guardar(paciente)
        assertNull(crear(ADMINISTRADOR, datos).valorExitoso().fechaHora)
    }

    @Test
    fun `de todo el dia guarda el mediodia y sin fecha no aplica`() = runTest {
        personas.guardar(paciente)
        val conHora = datos.copy(fechaHora = Instant.parse("2026-06-20T03:00:00Z"), todoElDia = true)
        val creado = crear(ADMINISTRADOR, conHora).valorExitoso()
        // Las 3:00 UTC del 20 son todavía el 19 en Bogotá.
        assertEquals(Instant.parse("2026-06-19T17:00:00Z"), creado.fechaHora)
        assertTrue(creado.todoElDia)
        assertFalse(crear(ADMINISTRADOR, datos.copy(todoElDia = true)).valorExitoso().todoElDia)
    }

    @Test
    fun `un lector no puede crear`() = runTest {
        assertRechaza(ErrorDominio.SinPermiso, datos, LECTOR)
    }

    @Test
    fun `exige titulo`() = runTest {
        assertRechaza(ErrorDominio.CampoObligatorio(Campo.TITULO), datos.copy(titulo = " "))
    }

    @Test
    fun `la persona debe existir y ser paciente`() = runTest {
        val pariente = personaFicticia(2)
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.PERSONA), datos.copy(pacienteId = pariente.id))
        personas.guardar(pariente)
        assertRechaza(ErrorDominio.NoEsPaciente, datos.copy(pacienteId = pariente.id))
    }

    @Test
    fun `la especialidad debe existir`() = runTest {
        assertRechaza(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            datos.copy(especialidadId = EspecialidadId(uuidFicticio(99))),
        )
    }

    @Test
    fun `el documento de origen debe existir y ser visible`() = runTest {
        val privado = documentoFicticio(1, paciente.id, privado = true)
        val conOrigen = datos.copy(documentoOrigenId = privado.id)
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO), conOrigen)
        documentos.agregar(privado)
        assertRechaza(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO), conOrigen, COLABORADOR)
        crear(ADMINISTRADOR, conOrigen).valorExitoso()
    }

    @Test
    fun `el documento de origen debe ser del mismo paciente`() = runTest {
        val ajeno = documentoFicticio(1, personaFicticia(2).id)
        documentos.agregar(ajeno)
        assertRechaza(ErrorDominio.DocumentoDeOtroPaciente, datos.copy(documentoOrigenId = ajeno.id))
    }
}
