package com.naghellymoreno.yarumo.data.archivos

import android.media.ExifInterface
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento.Companion.MAXIMO_BYTES
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.ArchivoPreparado
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Usa carpetas propias dentro del APK de pruebas; no toca los archivos de la app. */
class AlmacenArchivosAndroidTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val raiz = File(contexto.filesDir, "prueba-almacen").apply { mkdirs() }
    private val archivos = File(raiz, "files").apply { mkdirs() }
    private val origen = File(raiz, "Informe ficticio.pdf")
    private var libres = Long.MAX_VALUE / 2
    private val almacen = nuevoAlmacen()
    private val id = DocumentoId(UUID(7, 1))

    private fun nuevoAlmacen() =
        AlmacenArchivosAndroid(archivos, File(raiz, "cache"), contexto.contentResolver) { libres }

    @After
    fun limpiar() {
        raiz.deleteRecursively()
    }

    private suspend fun preparar(almacen: AlmacenArchivosAndroid = this.almacen): ArchivoPreparado {
        val resultado = almacen.preparar(id, Uri.fromFile(origen).toString())
        return (resultado as? Resultado.Exito)?.valor ?: throw AssertionError("Falló: $resultado")
    }

    private suspend fun assertRechaza(error: ErrorDominio, origen: String? = Uri.fromFile(this.origen).toString()) {
        assertEquals(Resultado.Fallo(error), almacen.preparar(id, origen))
        assertTrue("No debe quedar nada", File(archivos, "borradores").list().orEmpty().isEmpty())
    }

    private fun sha256(archivo: File) = MessageDigest.getInstance("SHA-256").digest(archivo.readBytes())
        .joinToString("") { "%02x".format(it) }

    @Test
    fun copiaElPdfSinCambiarloYLoConfirma() = runTest {
        ImagenesFicticias.pdf(origen)
        val preparado = preparar()
        assertEquals(FormatoArchivo.PDF, preparado.formato)
        assertEquals(origen.length(), preparado.tamanoBytes)
        assertEquals(sha256(origen), preparado.sha256)
        assertNotNull(almacen.miniatura(id))

        assertNull("Un borrador no se abre ni se comparte", almacen.original(id))

        val ruta = almacen.confirmar(id)
        assertEquals(File(archivos, ruta).path, almacen.original(id))
        assertEquals("documentos/${id.valor}", ruta)
        assertArrayEquals(origen.readBytes(), File(archivos, ruta).readBytes())
        assertEquals("Confirmar se puede repetir", ruta, almacen.confirmar(id))
        assertTrue(File(archivos, "borradores").list().orEmpty().isEmpty())
    }

    @Test
    fun procesaLaFotoDeLaCamaraYBorraLaOriginal() = runTest {
        val captura = File(almacen.nuevaCaptura(id))
        ImagenesFicticias.bicolor(captura, 2400, 1200)
        ImagenesFicticias.ponerExif(captura, ExifInterface.ORIENTATION_ROTATE_90)

        val preparado = (almacen.preparar(id, null) as Resultado.Exito).valor
        assertEquals(FormatoArchivo.JPEG, preparado.formato)
        assertFalse("La original lleva la ubicación", captura.exists())
        val final = File(archivos, almacen.confirmar(id))
        assertEquals(sha256(final), preparado.sha256)
        assertEquals(final.length(), preparado.tamanoBytes)
        assertFalse(ExifInterface(final.path).getLatLong(FloatArray(2)))
    }

    @Test
    fun trasUnCierreEncuentraElBorradorYLimpiaLasCopiasAMedias() = runTest {
        ImagenesFicticias.pdf(origen)
        val antes = preparar()
        File(archivos, "borradores/${UUID(7, 2)}.original.tmp").writeText("a medias")

        val otro = nuevoAlmacen()
        assertEquals(listOf(id), otro.listar())
        assertEquals(listOf(id.valor.toString()), File(archivos, "borradores").list()?.toList())
        assertTrue(origen.delete())
        assertEquals(antes.sha256, preparar(otro).sha256)
    }

    @Test
    fun trasUnCierreEncuentraLaFotoSinProcesarYNoLaVacia() = runTest {
        ImagenesFicticias.bicolor(File(almacen.nuevaCaptura(id)), 400, 200)
        File(almacen.nuevaCaptura(DocumentoId(UUID(7, 2)))).createNewFile()
        assertEquals(listOf(id), nuevoAlmacen().listar())
    }

    @Test
    fun confirmarBorraUnaCapturaQueHayaQuedado() = runTest {
        ImagenesFicticias.pdf(origen)
        preparar()
        val captura = File(almacen.nuevaCaptura(id)).apply { writeText("resto") }
        almacen.confirmar(id)
        assertFalse(captura.exists())
    }

    @Test
    fun alAbrirBorraLaOriginalDeUnaFotoYaProcesada() = runTest {
        ImagenesFicticias.pdf(origen)
        preparar()
        val captura = File(almacen.nuevaCaptura(id)).apply { writeText("resto") }
        assertEquals(listOf(id), nuevoAlmacen().listar())
        assertFalse(captura.exists())
        assertTrue("El borrador se conserva", File(archivos, "borradores/${id.valor}").exists())
    }

    @Test
    fun descartarAvisaSiElArchivoNoSePudoBorrar() = runTest {
        // Una carpeta con contenido no se puede borrar: simula el fallo.
        File(archivos, "borradores/${id.valor}/dentro").mkdirs()
        val fallo = runCatching { almacen.descartar(id) }.exceptionOrNull()
        assertTrue("Falló con $fallo", fallo is IOException)
    }

    @Test
    fun aceptaUnPdfDe50MbYCortaUnoMayor() = runTest {
        fun pdfDe(bytes: Long) = RandomAccessFile(origen, "rw").use {
            it.setLength(bytes)
            it.write("%PDF-1.7".toByteArray())
        }
        pdfDe(MAXIMO_BYTES + 1)
        assertRechaza(ErrorDominio.ArchivoMuyGrande(MAXIMO_BYTES))
        pdfDe(MAXIMO_BYTES)
        assertEquals(MAXIMO_BYTES, preparar().tamanoBytes)
    }

    @Test
    fun explicaPorQueNoPudoPreparar() = runTest {
        origen.writeText("Esto no es un documento")
        assertRechaza(ErrorDominio.FormatoNoPermitido)
        origen.writeText("")
        assertRechaza(ErrorDominio.ArchivoVacio)
        assertRechaza(ErrorDominio.ArchivoVacio, origen = null)
        assertRechaza(ErrorDominio.ArchivoIlegible, origen = "content://com.ficticio.inexistente/1")
        ImagenesFicticias.pdf(origen)
        libres = 1_000
        assertRechaza(ErrorDominio.EspacioInsuficiente)
    }

    @Test
    fun descartarBorraElBorradorYSuMiniatura() = runTest {
        ImagenesFicticias.pdf(origen)
        preparar()
        val miniatura = File(almacen.miniatura(id)!!)
        almacen.descartar(id)
        assertFalse(miniatura.exists())
        assertTrue(almacen.listar().isEmpty())
        assertNull(almacen.miniatura(id))
        assertTrue("Solo se borra la copia", origen.exists())
    }
}
