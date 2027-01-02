package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AlmacenArchivosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAuditoriaEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.AccionAuditoria
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoria
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoriaId
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CompartirDocumentoTest {
    private val documentos = RepositorioDocumentosEnMemoria()
    private val archivos = AlmacenArchivosEnMemoria()
    private val auditoria = RepositorioAuditoriaEnMemoria()
    private val reloj = RelojFijo()
    private val compartir = CompartirDocumento(documentos, archivos, auditoria, GeneradorIdSecuencial(), reloj)
    private val paciente = personaFicticia(1, esPaciente = true)

    private suspend fun agregar(privado: Boolean = false, conArchivo: Boolean = true): Documento {
        val documento = documentoFicticio(10, paciente.id, privado)
        documentos.agregar(documento)
        if (conArchivo) archivos.confirmar(documento.id)
        return documento
    }

    @Test
    fun `el lector comparte lo que puede ver y queda registrado`() = runTest {
        val documento = agregar()
        val archivo = compartir(LECTOR, documento.id).valorExitoso()

        assertEquals(archivos.original(documento.id), archivo.ruta)
        assertEquals(documento.metadatos.titulo, archivo.titulo)
        assertEquals(
            listOf(
                EventoAuditoria(
                    EventoAuditoriaId(UUID(0, 1)), AccionAuditoria.COMPARTIR, documento.id,
                    LECTOR.usuarioId, reloj.ahora(),
                ),
            ),
            auditoria.eventos,
        )
    }

    @Test
    fun `un privado solo lo comparte el administrador`() = runTest {
        val documento = agregar(privado = true)
        listOf(LECTOR, COLABORADOR).forEach {
            assertFallo(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO), compartir(it, documento.id))
        }
        assertTrue(auditoria.eventos.isEmpty())
        compartir(ADMINISTRADOR, documento.id).valorExitoso()
        assertEquals(1, auditoria.eventos.size)
    }

    @Test
    fun `sin el archivo en el celular no comparte ni registra`() = runTest {
        val documento = agregar(conArchivo = false)
        assertFallo(ErrorDominio.ArchivoNoDisponible, compartir(ADMINISTRADOR, documento.id))
        assertTrue(auditoria.eventos.isEmpty())
    }

    @Test
    fun `si no se puede registrar no entrega el archivo`() = runTest {
        val documento = agregar()
        auditoria.fallar = true
        val resultado = runCatching { compartir(ADMINISTRADOR, documento.id) }
        assertTrue(resultado.exceptionOrNull() is IOException)
    }
}
