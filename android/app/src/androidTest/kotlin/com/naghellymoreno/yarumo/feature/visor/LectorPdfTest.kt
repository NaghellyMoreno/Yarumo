package com.naghellymoreno.yarumo.feature.visor

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** PDF inventados en la caché de la app, que se borran al terminar. */
class LectorPdfTest {
    private val archivo = File.createTempFile(
        "prueba-visor", ".pdf", InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
    )
    private val lector = LectorPdf(archivo)

    @After
    fun limpiar() {
        runBlocking { lector.cerrar() }
        archivo.delete()
    }

    /** Páginas de 100 x 100: la mitad izquierda del color de la página y la derecha sin pintar. */
    private fun crear(vararg colores: Int) {
        val pdf = PdfDocument()
        colores.forEachIndexed { i, color ->
            val pagina = pdf.startPage(PdfDocument.PageInfo.Builder(100, 100, i + 1).create())
            pagina.canvas.drawRect(0f, 0f, 50f, 100f, Paint().apply { this.color = color })
            pdf.finishPage(pagina)
        }
        archivo.outputStream().use(pdf::writeTo)
        pdf.close()
    }

    private fun Bitmap.colorEn(x: Int, y: Int) = getPixel(x, y)

    @Test
    fun dibujaCadaPaginaCentradaYConFondoBlanco() = runBlocking {
        crear(Color.RED, Color.BLUE)
        assertNull(lector.abrir())
        assertEquals(2, lector.paginas)

        val primera = lector.dibujar(0, LectorPdf.Vista(200, 400))!!
        assertEquals("El tamaño es el de la vista", 200 to 400, primera.width to primera.height)
        assertEquals(Color.RED, primera.colorEn(50, 200))
        assertEquals("Lo que el PDF no pinta es blanco", Color.WHITE, primera.colorEn(150, 200))
        assertEquals("Fuera de la página no dibuja", Color.TRANSPARENT, primera.colorEn(50, 20))
        assertEquals(Color.BLUE, lector.dibujar(1, LectorPdf.Vista(200, 400))!!.colorEn(50, 200))
    }

    @Test
    fun conZoomDibujaSoloLaParteVisible() = runBlocking {
        crear(Color.RED)
        lector.abrir()
        // Con escala 2, el borde entre los dos colores pasa de x = 100 a x = 200, menos el desplazamiento.
        val vista = lector.dibujar(0, LectorPdf.Vista(200, 200, escala = 2f, x = -150f))!!
        assertEquals(200 to 200, vista.width to vista.height)
        assertEquals(Color.RED, vista.colorEn(40, 100))
        assertEquals(Color.WHITE, vista.colorEn(60, 100))
    }

    @Test
    fun unArchivoDanadoNoCierraLaApp() = runBlocking {
        archivo.writeText("%PDF-1.7 dañado FICTICIO")
        assertEquals(LectorPdf.Falla.ILEGIBLE, lector.abrir())
        assertNull(lector.dibujar(0, LectorPdf.Vista(10, 10)))
        assertEquals("El archivo se conserva", "%PDF-1.7 dañado FICTICIO", archivo.readText())
    }

    @Test
    fun unaPaginaQueNoExisteYUnLectorCerradoNoDibujan() = runBlocking {
        crear(Color.RED)
        lector.abrir()
        assertNull(lector.dibujar(5, LectorPdf.Vista(10, 10)))
        assertNotNull(lector.dibujar(0, LectorPdf.Vista(10, 10)))
        lector.cerrar()
        assertNull(lector.dibujar(0, LectorPdf.Vista(10, 10)))
    }
}
