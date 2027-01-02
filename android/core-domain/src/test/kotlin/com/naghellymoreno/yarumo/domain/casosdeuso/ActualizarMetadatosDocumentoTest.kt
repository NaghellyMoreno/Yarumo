package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumentoId
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class ActualizarMetadatosDocumentoTest {
    private val hoy = RelojFijo().hoy()
    private val documentos = RepositorioDocumentosEnMemoria()
    private val actualizar =
        ActualizarMetadatosDocumento(documentos, RepositorioEspecialidadesEnMemoria(), RelojFijo())
    private val paciente = personaFicticia(1, esPaciente = true)
    private val documento = documentoFicticio(1, paciente.id, estado = EstadoProceso.LISTO)
    private val privado = documentoFicticio(2, paciente.id, privado = true)
    private val nuevos = documento.metadatos.copy(especialidadId = NEUROLOGIA, titulo = "Título nuevo")

    @Test
    fun `cambia los metadatos y conserva el archivo y el estado`() = runTest {
        documentos.agregar(documento)
        val resultado = actualizar(COLABORADOR, documento.id, nuevos).valorExitoso()

        assertEquals(documento.copy(metadatos = nuevos), resultado)
        assertEquals(listOf(resultado), documentos.todos)
    }

    @Test
    fun `un lector no puede actualizar`() = runTest {
        documentos.agregar(documento)
        assertFallo(ErrorDominio.SinPermiso, actualizar(LECTOR, documento.id, nuevos))
        assertEquals(listOf(documento), documentos.todos)
    }

    @Test
    fun `falla si el documento no existe`() = runTest {
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.DOCUMENTO),
            actualizar(ADMINISTRADOR, documento.id, nuevos),
        )
    }

    @Test
    fun `un privado no existe para el colaborador`() = runTest {
        documentos.agregar(privado)
        assertFallo(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO), actualizar(COLABORADOR, privado.id, nuevos))
        assertEquals(listOf(privado), documentos.todos)
    }

    @Test
    fun `un colaborador no puede marcar como privado`() = runTest {
        documentos.agregar(documento)
        assertFallo(
            ErrorDominio.SinPermiso,
            actualizar(COLABORADOR, documento.id, nuevos.copy(privado = true)),
        )
        assertEquals(listOf(documento), documentos.todos)
    }

    @Test
    fun `un administrador puede quitar la marca de privado`() = runTest {
        documentos.agregar(privado)
        assertFalse(actualizar(ADMINISTRADOR, privado.id, nuevos).valorExitoso().metadatos.privado)
    }

    @Test
    fun `valida titulo fecha y catalogos`() = runTest {
        documentos.agregar(documento)
        val casos = mapOf(
            nuevos.copy(titulo = "") to ErrorDominio.CampoObligatorio(Campo.TITULO),
            nuevos.copy(fechaDocumento = hoy.plusDays(1)) to ErrorDominio.FechaFutura(Campo.FECHA_DOCUMENTO),
            nuevos.copy(especialidadId = EspecialidadId(uuidFicticio(99))) to
                ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            nuevos.copy(tipoId = TipoDocumentoId(uuidFicticio(99))) to
                ErrorDominio.NoEncontrado(Entidad.TIPO_DOCUMENTO),
        )
        casos.forEach { (metadatos, error) ->
            assertFallo(error, actualizar(ADMINISTRADOR, documento.id, metadatos))
        }
        assertEquals(listOf(documento), documentos.todos)
    }

    @Test
    fun `recorta la parte del cuerpo y no guarda una en blanco`() = runTest {
        documentos.agregar(documento)
        suspend fun guardada(parte: String) =
            actualizar(ADMINISTRADOR, documento.id, nuevos.copy(parteCuerpo = parte)).valorExitoso().metadatos.parteCuerpo
        assertEquals("Tórax", guardada("  Tórax "))
        assertEquals(null, guardada("   "))
    }
}
