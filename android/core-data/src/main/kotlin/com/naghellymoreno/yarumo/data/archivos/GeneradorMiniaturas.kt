package com.naghellymoreno.yarumo.data.archivos

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.roundToInt

/** Miniaturas en la caché: si el sistema las borra, se vuelven a crear. */
internal class GeneradorMiniaturas(private val carpeta: File) {

    fun archivoDe(nombre: String) = File(carpeta, "$nombre.jpg")

    /** `null` si el archivo no se puede mostrar; por ejemplo, un PDF con contraseña. */
    fun obtener(original: File, nombre: String): File? {
        val miniatura = archivoDe(nombre)
        if (miniatura.length() > 0) return miniatura
        carpeta.mkdirs()
        val parcial = File(carpeta, "$nombre.tmp")
        return try {
            val creada = if (ReglasArchivo.esPdf(original.inicio())) {
                primeraPagina(original, parcial)
                true
            } else {
                ProcesadorFotos.procesar(original, parcial, LADO, CALIDAD)
            }
            miniatura.takeIf { creada && parcial.renameTo(it) }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            // Así avisa PdfRenderer que el PDF pide contraseña.
            null
        } catch (_: RuntimeException) {
            // Un PDF dañado puede fallar al abrir o al dibujar la página. El original no se toca.
            null
        } finally {
            parcial.borrarSobrante()
        }
    }

    private fun primeraPagina(pdf: File, salida: File) {
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { documento ->
                documento.openPage(0).use { pagina ->
                    val escala = LADO.toFloat() / maxOf(pagina.width, pagina.height)
                    val imagen = Bitmap.createBitmap(
                        (pagina.width * escala).roundToInt().coerceAtLeast(1),
                        (pagina.height * escala).roundToInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888,
                    )
                    try {
                        // PdfRenderer no pinta el fondo de la página.
                        imagen.eraseColor(Color.WHITE)
                        pagina.render(imagen, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        FileOutputStream(salida).use { imagen.compress(Bitmap.CompressFormat.JPEG, CALIDAD, it) }
                    } finally {
                        imagen.recycle()
                    }
                }
            }
        }
    }

    companion object {
        const val LADO = 320
        private const val CALIDAD = 80
    }
}

/** Primeros bytes, para reconocer el formato sin confiar en el nombre ni en el tipo que diga otra app. */
internal fun File.inicio(): ByteArray = inputStream().use { entrada ->
    val bytes = ByteArray(ReglasArchivo.BYTES_PARA_FIRMA)
    var total = 0
    while (total < bytes.size) {
        val leidos = entrada.read(bytes, total, bytes.size - total)
        if (leidos < 0) break
        total += leidos
    }
    bytes.copyOf(total)
}
