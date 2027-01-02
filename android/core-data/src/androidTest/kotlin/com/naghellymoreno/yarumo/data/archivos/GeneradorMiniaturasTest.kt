package com.naghellymoreno.yarumo.data.archivos

import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneradorMiniaturasTest {
    private val carpeta = File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
        "prueba-miniaturas",
    ).apply { mkdirs() }
    private val original = File(carpeta, "original")
    private val generador = GeneradorMiniaturas(File(carpeta, "salida"))

    @After
    fun limpiar() {
        carpeta.deleteRecursively()
    }

    @Test
    fun usaLaPrimeraPaginaDelPdf() {
        ImagenesFicticias.pdf(original)
        val imagen = BitmapFactory.decodeFile(generador.obtener(original, "a")!!.path)
        assertEquals(160 to 320, imagen.width to imagen.height)
        assertTrue(Color.red(imagen.getPixel(80, 160)) > 200)
    }

    @Test
    fun reduceLaFoto() {
        ImagenesFicticias.bicolor(original, 2000, 1000)
        val imagen = BitmapFactory.decodeFile(generador.obtener(original, "a")!!.path)
        assertEquals(320 to 160, imagen.width to imagen.height)
    }

    @Test
    fun laReutilizaYLaRecreaSiSeBorra() {
        ImagenesFicticias.bicolor(original, 2000, 1000)
        val primera = generador.obtener(original, "a")!!
        assertTrue(primera.setLastModified(1_000_000))
        assertEquals(1_000_000, generador.obtener(original, "a")!!.lastModified())
        assertTrue(primera.delete())
        assertNotNull(generador.obtener(original, "a"))
    }

    @Test
    fun unPdfDanadoNoTieneMiniaturaYSeConserva() {
        original.writeText("%PDF-1.7 dañado")
        val antes = original.readBytes().toList()
        assertNull(generador.obtener(original, "a"))
        assertEquals(antes, original.readBytes().toList())
        assertTrue("No debe dejar archivos a medias", File(carpeta, "salida").list().orEmpty().isEmpty())
    }
}
