package com.naghellymoreno.yarumo.data.archivos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.os.Build
import android.os.Debug
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class ProcesadorFotosTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val carpeta = File(instrumentacion.targetContext.cacheDir, "prueba-fotos").apply { mkdirs() }
    private val foto = File(carpeta, "foto")
    private val salida = File(carpeta, "salida")

    @After
    fun limpiar() {
        carpeta.deleteRecursively()
    }

    private fun procesada(): Bitmap {
        assertTrue(ProcesadorFotos.procesar(foto, salida))
        return BitmapFactory.decodeFile(salida.path)
    }

    /** Solo distingue rojo de azul: comprimir en JPEG o HEIC cambia un poco los colores. */
    private fun assertColor(esperado: Int, imagen: Bitmap, x: Float, y: Float) {
        val color = imagen.getPixel((imagen.width * x).toInt(), (imagen.height * y).toInt())
        val cerca = listOf(
            Color.red(color) - Color.red(esperado),
            Color.green(color) - Color.green(esperado),
            Color.blue(color) - Color.blue(esperado),
        ).all { it in -60..60 }
        assertTrue("Se esperaba ${Integer.toHexString(esperado)} y hay ${Integer.toHexString(color)}", cerca)
    }

    @Test
    fun reduceElLadoMayorA2000() {
        ImagenesFicticias.bicolor(foto, 4000, 3000)
        val imagen = procesada()
        assertEquals(2000 to 1500, imagen.width to imagen.height)
    }

    @Test
    fun noAgrandaUnaFotoPequena() {
        ImagenesFicticias.bicolor(foto, 640, 480)
        val imagen = procesada()
        assertEquals(640 to 480, imagen.width to imagen.height)
    }

    /** Dónde debe quedar la mitad izquierda (roja) y la derecha (azul) según cada orientación. */
    @Test
    fun aplicaTodasLasOrientacionesExif() {
        val izquierda = 0.1f to 0.5f
        val derecha = 0.9f to 0.5f
        val arriba = 0.5f to 0.1f
        val abajo = 0.5f to 0.9f
        val casos = mapOf(
            ExifInterface.ORIENTATION_NORMAL to (izquierda to derecha),
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL to (derecha to izquierda),
            ExifInterface.ORIENTATION_ROTATE_180 to (derecha to izquierda),
            ExifInterface.ORIENTATION_FLIP_VERTICAL to (izquierda to derecha),
            ExifInterface.ORIENTATION_TRANSPOSE to (arriba to abajo),
            ExifInterface.ORIENTATION_ROTATE_90 to (arriba to abajo),
            ExifInterface.ORIENTATION_TRANSVERSE to (abajo to arriba),
            ExifInterface.ORIENTATION_ROTATE_270 to (abajo to arriba),
        )
        casos.forEach { (orientacion, lugares) ->
            ImagenesFicticias.bicolor(foto, 2400, 1200)
            ImagenesFicticias.ponerExif(foto, orientacion)
            val imagen = procesada()
            val (rojo, azul) = lugares
            val vertical = rojo.first == 0.5f
            assertEquals(
                "Orientación $orientacion",
                if (vertical) 1000 to 2000 else 2000 to 1000,
                imagen.width to imagen.height,
            )
            assertColor(Color.RED, imagen, rojo.first, rojo.second)
            assertColor(Color.BLUE, imagen, azul.first, azul.second)
        }
    }

    @Test
    fun eliminaLaUbicacionYLosDemasMetadatos() {
        ImagenesFicticias.bicolor(foto, 2400, 1200)
        ImagenesFicticias.ponerExif(foto, ExifInterface.ORIENTATION_ROTATE_90)
        assertTrue("La foto de prueba debe tener ubicación", ExifInterface(foto.path).getLatLong(FloatArray(2)))

        procesada()
        val exif = ExifInterface(salida.path)
        assertFalse(exif.getLatLong(FloatArray(2)))
        listOf(
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_DATETIME,
        ).forEach { assertNull(it, exif.getAttribute(it)) }
        val bytes = salida.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse("No debe quedar el bloque EXIF", "Exif\u0000\u0000" in bytes)
        assertFalse("MarcaFicticia" in bytes)
    }

    @Test
    fun convierteUnPngAJpeg() {
        ImagenesFicticias.bicolor(foto, 300, 200, Bitmap.CompressFormat.PNG)
        procesada()
        assertEquals(listOf(0xFF, 0xD8), salida.readBytes().take(2).map { it.toInt() and 0xFF })
    }

    @Test
    fun enderezaUnaFotoHeic() {
        assumeTrue("Android 8 no lee HEIC", Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
        instrumentacion.context.assets.open("foto_ficticia_girada.heic").use { entrada ->
            foto.outputStream().use(entrada::copyTo)
        }
        val imagen = procesada()
        assertEquals(100 to 200, imagen.width to imagen.height)
        assertColor(Color.RED, imagen, 0.5f, 0.1f)
        assertColor(Color.BLUE, imagen, 0.5f, 0.9f)
    }

    @Test
    fun rechazaLoQueNoEsUnaImagen() {
        foto.writeText("Esto no es una foto")
        assertFalse(ProcesadorFotos.procesar(foto, salida))
        assertFalse(salida.exists())
    }

    /** Deja en el registro (etiqueta T-15) el tamaño, el tiempo y el pico de memoria de dos fotos. */
    @Test
    fun mideUnaFotoTipicaYUnaDe50Megapixeles() {
        listOf(4080 to 3060, 8160 to 6120).forEach { (ancho, alto) ->
            ImagenesFicticias.hojaConTexto(foto, ancho, alto)
            Runtime.getRuntime().gc()
            Thread.sleep(300)
            val inicial = Debug.getNativeHeapAllocatedSize()
            var pico = inicial
            var midiendo = true
            val medidor = thread {
                while (midiendo) {
                    pico = maxOf(pico, Debug.getNativeHeapAllocatedSize())
                    Thread.sleep(2)
                }
            }
            val inicio = System.nanoTime()
            val imagen = procesada().also { it.recycle() }
            val ms = (System.nanoTime() - inicio) / 1_000_000
            midiendo = false
            medidor.join()
            val picoMb = (pico - inicial) / (1024 * 1024)
            val tamanos = "${foto.length() / 1024} KB -> ${salida.length() / 1024} KB"
            Log.i("T-15", "$ancho x $alto: $tamanos, $ms ms, pico $picoMb MB")
            assertEquals(2000, maxOf(imagen.width, imagen.height))
            assertTrue("Pico de $picoMb MB", picoMb < 100)
            assertTrue(salida.length() < 3L * 1024 * 1024)
        }
    }
}
