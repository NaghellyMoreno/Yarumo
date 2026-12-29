package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositorioDocumentosRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy {
        RepositorioDocumentosRoom(base.documentoDao(), base.tipoDocumentoDao(), escritura)
    }

    private val documento = ModelosFicticios.documento

    @Test
    fun agregaYActualizaMetadatosConSuOutbox() = runTest {
        val nuevos = documento.metadatos.copy(titulo = "Título corregido", privado = false)
        comprobarCreacionYCambio(
            tabla = "documentos",
            id = documento.id.valor,
            sync = { base.documentoDao().obtenerConEliminadas(documento.id.valor)?.sync },
            crear = {
                repositorio.agregar(documento)
                assertEquals(documento, repositorio.observar(documento.id).first())
            },
            cambiar = { repositorio.actualizarMetadatos(documento.id, nuevos) },
        )

        assertEquals(
            listOf(documento.copy(metadatos = nuevos)),
            repositorio.observarDelPaciente(documento.pacienteId).first(),
        )
        assertFalse("estado_proceso" in outbox().last().cargaJson)
    }

    @Test
    fun agregarDosVecesFallaYNoCambiaNada() = runTest {
        repositorio.agregar(documento)

        assertThrows(IllegalStateException::class.java) {
            runBlocking { repositorio.agregar(documento.copy(rutaArchivo = "otro.pdf")) }
        }
        assertEquals(documento, repositorio.observar(documento.id).first())
        assertEquals(1, outbox().size)
    }

    @Test
    fun unDocumentoEliminadoSigueRegistrado() = runTest {
        assertFalse(repositorio.estaRegistrado(documento.id))
        repositorio.agregar(documento)
        assertTrue(repositorio.estaRegistrado(documento.id))
        base.documentoDao().eliminar(documento.id.valor, Instant.EPOCH)
        assertTrue(repositorio.estaRegistrado(documento.id))
    }

    @Test
    fun actualizarUnDocumentoInexistenteFallaSinDejarOutbox() = runTest {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { repositorio.actualizarMetadatos(documento.id, documento.metadatos) }
        }
        assertEquals(0, outbox().size)
    }

    @Test
    fun entregaLosTiposIniciales() = runTest {
        assertEquals(TIPOS_DOCUMENTO_INICIALES, repositorio.observarTipos().first())
    }
}
