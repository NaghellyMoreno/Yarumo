package com.naghellymoreno.yarumo.feature.documentos

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.domain.casosdeuso.CompartirDocumento
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprueba qué puede salir de la app con el proveedor real. No lee ni cambia los archivos de la app:
 * crea uno propio, con un nombre nuevo, y lo borra.
 */
class ProveedorArchivosTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val autoridad = "${contexto.packageName}.archivos"
    private val nombre = UUID.randomUUID().toString()

    private fun pedir(archivo: File) = FileProvider.getUriForFile(contexto, autoridad, archivo)

    @Test
    fun noEntregaNadaFueraDeCapturasYDocumentos() {
        val privados = listOf(
            File(contexto.filesDir, nombre),
            File(contexto.filesDir, "borradores/$nombre"),
            File(contexto.filesDir, "datastore/$nombre"),
            File(contexto.noBackupFilesDir, "yarumo.db"),
            File(contexto.noBackupFilesDir, "yarumo.clave"),
            File(contexto.cacheDir, "miniaturas/$nombre.jpg"),
            File(contexto.dataDir, "shared_prefs/$nombre"),
            // Sale de la carpeta permitida con "..".
            File(contexto.filesDir, "documentos/../borradores/$nombre"),
            File(contexto.filesDir, "documentos/../../no_backup/yarumo.clave"),
        )
        privados.forEach {
            assertThrows(it.path, IllegalArgumentException::class.java) { pedir(it) }
        }
    }

    /** Lo que intentaría otra app: escribir la dirección a mano. */
    @Test
    fun noAbreDireccionesInventadas() {
        val inventadas = listOf(
            "documentos/..%2F..%2Fno_backup%2Fyarumo.clave",
            "documentos/..%2Fborradores%2F$nombre",
            "capturas/..%2F..%2Fno_backup%2Fyarumo.db",
            "files/documentos/$nombre",
            "no_backup/yarumo.clave",
        )
        inventadas.forEach { ruta ->
            val uri = Uri.parse("content://$autoridad/$ruta")
            val error = runCatching { contexto.contentResolver.openInputStream(uri)?.close() }.exceptionOrNull()
            assertTrue("$ruta: $error", error is SecurityException || error is IllegalArgumentException)
        }
    }

    @Test
    fun soloExponeDosCarpetasYNoEstaExportado() {
        assertEquals("/capturas/$nombre", pedir(File(contexto.filesDir, "capturas/$nombre")).path)
        assertEquals("/documentos/$nombre", pedir(File(contexto.filesDir, "documentos/$nombre")).path)
        val proveedor = checkNotNull(contexto.packageManager.resolveContentProvider(autoridad, 0))
        assertFalse(proveedor.exported)
        assertTrue(proveedor.grantUriPermissions)
    }

    @Test
    fun compartirDaSoloLecturaDeUnArchivoConSuNombreYTipo() {
        val archivo = File(contexto.filesDir, "documentos/$nombre")
        val carpetaNueva = archivo.parentFile!!.mkdirs()
        try {
            archivo.writeText("%PDF-1.7 FICTICIO")
            val intent = contexto.intentDeCompartir(
                CompartirDocumento.Archivo(archivo.path, "Radiografía FICTICIA", FormatoArchivo.PDF),
            )
            val uri = intent.clipData!!.getItemAt(0).uri
            assertEquals(1, intent.clipData!!.itemCount)
            assertEquals("application/pdf", intent.type)
            assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)

            val contenido = contexto.contentResolver
            assertEquals("application/pdf", contenido.getType(uri))
            contenido.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)!!.use {
                it.moveToFirst()
                assertEquals("Radiografía FICTICIA.pdf", it.getString(0))
            }
            assertEquals("%PDF-1.7 FICTICIO", contenido.openInputStream(uri)!!.use { it.readBytes().decodeToString() })
        } finally {
            archivo.delete()
            if (carpetaNueva) archivo.parentFile!!.delete()
        }
    }
}
