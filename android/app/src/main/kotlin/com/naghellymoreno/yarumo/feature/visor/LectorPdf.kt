package com.naghellymoreno.yarumo.feature.visor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Dibuja un PDF de a una página. PdfRenderer no admite dos hilos ni dos páginas abiertas: todo pasa por
 * un turno. Las imágenes tienen el tamaño de la vista, así que un PDF enorme no gasta más memoria (RNF-02).
 */
internal class LectorPdf(private val archivo: File) {
    enum class Falla { CON_CONTRASENA, ILEGIBLE }

    /** La parte de la página que se ve: una vista de [ancho] x [alto] con su zoom. */
    data class Vista(
        val ancho: Int,
        val alto: Int,
        val escala: Float = 1f,
        val x: Float = 0f,
        val y: Float = 0f,
    )

    private val turno = Mutex()
    private var descriptor: ParcelFileDescriptor? = null
    private var pdf: PdfRenderer? = null

    var paginas = 0
        private set

    /** `null` si se abrió bien. */
    suspend fun abrir(): Falla? = enTurno {
        try {
            val abierto = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor = abierto
            pdf = PdfRenderer(abierto).also { paginas = it.pageCount }
            if (paginas > 0) null else Falla.ILEGIBLE
        } catch (_: SecurityException) {
            // Así avisa PdfRenderer que el PDF pide contraseña.
            Falla.CON_CONTRASENA
        } catch (_: IOException) {
            Falla.ILEGIBLE
        } catch (_: RuntimeException) {
            Falla.ILEGIBLE
        }
    }

    /** La página centrada y completa dentro de la vista, con el zoom aplicado. `null` si no se puede dibujar. */
    suspend fun dibujar(indice: Int, vista: Vista): Bitmap? = enTurno {
        try {
            pdf?.openPage(indice)?.use { pagina ->
                val ajuste = minOf(vista.ancho.toFloat() / pagina.width, vista.alto.toFloat() / pagina.height)
                val matriz = Matrix().apply {
                    postScale(ajuste, ajuste)
                    postTranslate((vista.ancho - pagina.width * ajuste) / 2, (vista.alto - pagina.height * ajuste) / 2)
                    postScale(vista.escala, vista.escala)
                    postTranslate(vista.x, vista.y)
                }
                val imagen = Bitmap.createBitmap(vista.ancho, vista.alto, Bitmap.Config.ARGB_8888)
                // PdfRenderer no pinta el fondo de la página.
                Canvas(imagen).apply {
                    concat(matriz)
                    drawRect(0f, 0f, pagina.width.toFloat(), pagina.height.toFloat(), Paint().apply { color = Color.WHITE })
                }
                pagina.render(imagen, null, matriz, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                imagen
            }
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            // Una página dañada no impide ver las demás.
            null
        }
    }

    /** Espera a que termine la página que se esté dibujando. Después ya no dibuja nada. */
    suspend fun cerrar() = withContext(NonCancellable) {
        enTurno {
            // Cerrar PdfRenderer también cierra el descriptor; si no se alcanzó a crear, hay que cerrarlo aquí.
            pdf?.close() ?: descriptor?.close()
            pdf = null
            descriptor = null
        }
    }

    private suspend fun <T> enTurno(bloque: () -> T): T =
        turno.withLock { withContext(Dispatchers.IO) { bloque() } }
}
