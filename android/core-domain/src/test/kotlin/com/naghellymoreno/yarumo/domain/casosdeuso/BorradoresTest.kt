package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AlmacenArchivosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** [PrepararArchivo], [DescartarBorrador] y [BuscarBorrador]. */
class BorradoresTest {
    private val documentos = RepositorioDocumentosEnMemoria()
    private val archivos = AlmacenArchivosEnMemoria()
    private val preparar = PrepararArchivo(archivos)
    private val descartar = DescartarBorrador(documentos, archivos)
    private val buscar = BuscarBorrador(documentos, archivos)
    private val id = DocumentoId(uuidFicticio(1))
    private val registrado = documentoFicticio(2, personaFicticia(1).id)

    private suspend fun registrar() {
        documentos.agregar(registrado)
        archivos.confirmar(registrado.id)
    }

    @Test
    fun `un colaborador prepara un archivo`() = runTest {
        assertEquals(id, preparar(COLABORADOR, id, "content://ficticio/1").valorExitoso().id)
        assertEquals(setOf(id), archivos.borradores)
    }

    @Test
    fun `un lector no copia nada`() = runTest {
        assertFallo(ErrorDominio.SinPermiso, preparar(LECTOR, id, "content://ficticio/1"))
        assertTrue(archivos.origenes.isEmpty())
    }

    @Test
    fun `devuelve el error del almacén`() = runTest {
        archivos.error = ErrorDominio.EspacioInsuficiente
        assertFallo(ErrorDominio.EspacioInsuficiente, preparar(ADMINISTRADOR, id, null))
    }

    @Test
    fun `descarta un borrador`() = runTest {
        preparar(ADMINISTRADOR, id, null)
        assertTrue(descartar(id))
        assertTrue(archivos.borradores.isEmpty())
    }

    @Test
    fun `nunca descarta el archivo de un documento`() = runTest {
        registrar()
        assertFalse(descartar(registrado.id))
        assertEquals(setOf(registrado.id), archivos.confirmados)
    }

    @Test
    fun `encuentra el borrador y omite los archivos con documento`() = runTest {
        registrar()
        assertNull(buscar())
        preparar(ADMINISTRADOR, id, null)
        assertEquals(id, buscar())
    }

    @Test
    fun `encuentra un archivo definitivo que se quedó sin fila`() = runTest {
        archivos.confirmar(id)
        assertEquals(id, buscar())
    }
}
