package com.naghellymoreno.yarumo.feature.depuracion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Da los archivos de ejemplo. Es una interfaz para probar la carga sin Android. */
interface ArchivosEjemplo {
    /** Crea un archivo temporal, da su dirección a [usar] y lo borra al terminar. */
    suspend fun <T> conArchivo(
        titulo: String,
        foto: Boolean,
        paginas: Int = 1,
        usar: suspend (origen: String) -> T,
    ): T
}

/** Dibuja en el celular los archivos de ejemplo: así no hay ninguno en el APK ni en el repositorio. */
class ArchivosEjemploDibujados @Inject constructor(
    @ApplicationContext private val contexto: Context,
) : ArchivosEjemplo {

    override suspend fun <T> conArchivo(
        titulo: String,
        foto: Boolean,
        paginas: Int,
        usar: suspend (origen: String) -> T,
    ): T {
        val archivo = withContext(Dispatchers.IO) {
            File.createTempFile("ejemplo", if (foto) ".jpg" else ".pdf", contexto.cacheDir).also {
                if (foto) escribirFoto(it, titulo) else escribirPdf(it, titulo, paginas)
            }
        }
        return try {
            usar(Uri.fromFile(archivo).toString())
        } finally {
            // Es temporal y lo creó esta función: la app ya tiene su propia copia.
            archivo.delete()
        }
    }

    private fun escribirPdf(archivo: File, titulo: String, paginas: Int) {
        val pdf = PdfDocument()
        try {
            for (numero in 1..paginas) {
                val pagina = pdf.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numero).create())
                dibujar(pagina.canvas, if (paginas == 1) titulo else "$titulo · página $numero")
                pdf.finishPage(pagina)
            }
            archivo.outputStream().use(pdf::writeTo)
        } finally {
            pdf.close()
        }
    }

    private fun escribirFoto(archivo: File, titulo: String) {
        val imagen = Bitmap.createBitmap(ANCHO, ALTO, Bitmap.Config.ARGB_8888)
        dibujar(Canvas(imagen), titulo)
        archivo.outputStream().use { imagen.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        imagen.recycle()
    }

    private fun dibujar(lienzo: Canvas, titulo: String) {
        lienzo.drawColor(Color.WHITE)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        pincel.textSize = 56f
        lienzo.drawText("FICTICIO", 40f, 120f, pincel)
        pincel.textSize = 24f
        lienzo.drawText(titulo, 40f, 190f, pincel)
        lienzo.drawText("Datos inventados para probar Yarumo.", 40f, 240f, pincel)
        pincel.color = Color.LTGRAY
        repeat(14) { lienzo.drawRect(40f, 300f + it * 34, ANCHO - 40f, 312f + it * 34, pincel) }
    }

    private companion object {
        /** A4 en puntos. */
        const val ANCHO = 595
        const val ALTO = 842
    }
}
