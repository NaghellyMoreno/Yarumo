package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LABORATORIO
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumentoId
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AgregarDocumentoTest {
    private val hoy = RelojFijo().hoy()
    private val personas = RepositorioPersonasEnMemoria()
    private val documentos = RepositorioDocumentosEnMemoria()
    private val agregar = AgregarDocumento(
        documentos,
        personas,
        RepositorioEspecialidadesEnMemoria(),
        GeneradorIdSecuencial(),
        RelojFijo(),
    )
    private val paciente = personaFicticia(1, esPaciente = true)
    private val metadatos = MetadatosDocumento(CARDIOLOGIA, LABORATORIO, "Hemograma")
    private val archivo = AgregarDocumento.Archivo("ficticio/a.pdf", "application/pdf", 1_000, "sha-ficticio")

    private suspend fun assertRechaza(
        error: ErrorDominio,
        actor: Actor = ADMINISTRADOR,
        metadatos: MetadatosDocumento = this.metadatos,
        archivo: AgregarDocumento.Archivo = this.archivo,
    ) {
        personas.guardar(paciente)
        assertFallo(error, agregar(actor, paciente.id, metadatos, archivo))
        assertTrue(documentos.todos.isEmpty(), "No debe guardar nada si falla")
    }

    @Test
    fun `agrega un documento guardado localmente`() = runTest {
        personas.guardar(paciente)
        val documento = agregar(COLABORADOR, paciente.id, metadatos.copy(titulo = " Hemograma "), archivo)
            .valorExitoso()

        assertEquals(EstadoProceso.GUARDADO_LOCAL, documento.estadoProceso)
        assertEquals(metadatos, documento.metadatos)
        assertEquals(COLABORADOR.usuarioId, documento.creadoPor)
        assertEquals(archivo.ruta, documento.rutaArchivo)
        assertEquals(archivo.sha256, documento.sha256)
        assertEquals(listOf(documento), documentos.todos)
    }

    @Test
    fun `acepta PDF JPEG y PNG`() = runTest {
        personas.guardar(paciente)
        val formatos = listOf("application/pdf", "image/jpeg", "IMAGE/PNG").map {
            agregar(ADMINISTRADOR, paciente.id, metadatos, archivo.copy(mime = it)).valorExitoso().formato
        }
        assertEquals(listOf(FormatoArchivo.PDF, FormatoArchivo.JPEG, FormatoArchivo.PNG), formatos)
    }

    @Test
    fun `rechaza otros formatos`() = runTest {
        assertRechaza(ErrorDominio.FormatoNoPermitido, archivo = archivo.copy(mime = "image/heic"))
    }

    @Test
    fun `acepta exactamente 50 MB`() = runTest {
        personas.guardar(paciente)
        agregar(ADMINISTRADOR, paciente.id, metadatos, archivo.copy(tamanoBytes = 52_428_800)).valorExitoso()
    }

    @Test
    fun `rechaza mas de 50 MB`() = runTest {
        assertRechaza(
            ErrorDominio.ArchivoMuyGrande(52_428_800),
            archivo = archivo.copy(tamanoBytes = 52_428_801),
        )
    }

    @Test
    fun `rechaza un archivo vacio`() = runTest {
        assertRechaza(ErrorDominio.ArchivoVacio, archivo = archivo.copy(tamanoBytes = 0))
    }

    @Test
    fun `acepta la fecha de hoy y rechaza la de manana`() = runTest {
        assertRechaza(
            ErrorDominio.FechaFutura(Campo.FECHA_DOCUMENTO),
            metadatos = metadatos.copy(fechaDocumento = hoy.plusDays(1)),
        )
        agregar(ADMINISTRADOR, paciente.id, metadatos.copy(fechaDocumento = hoy), archivo).valorExitoso()
    }

    @Test
    fun `exige titulo`() = runTest {
        assertRechaza(ErrorDominio.CampoObligatorio(Campo.TITULO), metadatos = metadatos.copy(titulo = " "))
    }

    @Test
    fun `un lector no puede agregar`() = runTest {
        assertRechaza(ErrorDominio.SinPermiso, actor = LECTOR)
    }

    @Test
    fun `solo un administrador agrega privados`() = runTest {
        val privado = metadatos.copy(privado = true)
        assertRechaza(ErrorDominio.SinPermiso, actor = COLABORADOR, metadatos = privado)
        assertTrue(agregar(ADMINISTRADOR, paciente.id, privado, archivo).valorExitoso().metadatos.privado)
    }

    @Test
    fun `la persona debe existir y ser paciente`() = runTest {
        val pariente = personaFicticia(2)
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.PERSONA),
            agregar(ADMINISTRADOR, pariente.id, metadatos, archivo),
        )
        personas.guardar(pariente)
        assertFallo(ErrorDominio.NoEsPaciente, agregar(ADMINISTRADOR, pariente.id, metadatos, archivo))
        assertTrue(documentos.todos.isEmpty())
    }

    @Test
    fun `la especialidad y el tipo deben existir`() = runTest {
        assertRechaza(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            metadatos = metadatos.copy(especialidadId = EspecialidadId(uuidFicticio(99))),
        )
        assertRechaza(
            ErrorDominio.NoEncontrado(Entidad.TIPO_DOCUMENTO),
            metadatos = metadatos.copy(tipoId = TipoDocumentoId(uuidFicticio(99))),
        )
    }
}
