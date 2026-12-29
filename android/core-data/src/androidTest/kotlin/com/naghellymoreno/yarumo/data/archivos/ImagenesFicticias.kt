package com.naghellymoreno.yarumo.data.archivos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import java.io.File
import java.util.Random

/** Fotos y PDF inventados, creados por las propias pruebas (regla 10). */
internal object ImagenesFicticias {
    /** Mitad izquierda roja y mitad derecha azul, para comprobar los giros. */
    fun bicolor(archivo: File, ancho: Int, alto: Int, formato: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG) {
        crear(archivo, ancho, alto, formato, calidad = 95) { lienzo ->
            lienzo.drawColor(Color.BLUE)
            lienzo.drawRect(0f, 0f, ancho / 2f, alto.toFloat(), Paint().apply { color = Color.RED })
        }
    }

    /** Hoja con texto, sombra y grano, parecida a la foto de un informe. */
    fun hojaConTexto(archivo: File, ancho: Int, alto: Int) {
        crear(archivo, ancho, alto, Bitmap.CompressFormat.JPEG, calidad = 95) { lienzo ->
            lienzo.drawColor(Color.rgb(225, 220, 210))
            val azar = Random(1)
            val grano = Paint()
            repeat(400_000) {
                val tono = 195 + azar.nextInt(50)
                grano.color = Color.rgb(tono, tono, tono - 8)
                val x = azar.nextInt(ancho).toFloat()
                val y = azar.nextInt(alto).toFloat()
                lienzo.drawRect(x, y, x + 6, y + 6, grano)
            }
            val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(40, 40, 45)
                textSize = alto / 70f
            }
            val renglon = "Informe ficticio de prueba. Hemoglobina 14,0 g/dL. Valor inventado."
            var y = alto * 0.06f
            while (y < alto * 0.95f) {
                lienzo.drawText(renglon, ancho * 0.06f, y, texto)
                y += texto.textSize * 1.6f
            }
        }
    }

    private fun crear(
        archivo: File,
        ancho: Int,
        alto: Int,
        formato: Bitmap.CompressFormat,
        calidad: Int,
        dibujar: (Canvas) -> Unit,
    ) {
        val imagen = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        dibujar(Canvas(imagen))
        archivo.parentFile?.mkdirs()
        archivo.outputStream().use { imagen.compress(formato, calidad, it) }
        imagen.recycle()
    }

    /** Coordenadas inventadas, celular inventado y la orientación que se pida. */
    fun ponerExif(foto: File, orientacion: Int) = ExifInterface(foto.path).run {
        setAttribute(ExifInterface.TAG_ORIENTATION, orientacion.toString())
        setAttribute(ExifInterface.TAG_GPS_LATITUDE, "1/1,2/1,3/1")
        setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "4/1,5/1,6/1")
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "W")
        setAttribute(ExifInterface.TAG_MAKE, "MarcaFicticia")
        setAttribute(ExifInterface.TAG_DATETIME, "2026:01:02 03:04:05")
        saveAttributes()
    }

    /** Una página roja, más alta que ancha. */
    fun pdf(archivo: File) {
        archivo.parentFile?.mkdirs()
        val documento = PdfDocument()
        val pagina = documento.startPage(PdfDocument.PageInfo.Builder(300, 600, 1).create())
        pagina.canvas.drawColor(Color.RED)
        documento.finishPage(pagina)
        archivo.outputStream().use(documento::writeTo)
        documento.close()
    }
}
