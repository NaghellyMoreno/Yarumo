package com.naghellymoreno.yarumo.data.archivos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.roundToInt

/**
 * Deja las fotos derechas, con el lado mayor de hasta 2000 px y en JPEG al 85 % (RF-03). El JPEG se
 * crea desde los píxeles, así que no hereda ningún metadato: ni ubicación, ni fecha, ni celular.
 */
internal object ProcesadorFotos {
    const val LADO_MAXIMO = 2000
    private const val CALIDAD = 85
    private const val INTENTOS = 3

    /** Devuelve `false` si [foto] no es una imagen que este celular pueda leer. */
    fun procesar(foto: File, salida: File, ladoMaximo: Int = LADO_MAXIMO, calidad: Int = CALIDAD): Boolean {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(foto.path, medidas)
        if (medidas.outWidth <= 0 || medidas.outHeight <= 0) return false

        val giro = giroSegunExif(foto)
        var muestra = calcularMuestra(medidas.outWidth, medidas.outHeight, ladoMaximo)
        repeat(INTENTOS) {
            try {
                val original = leer(foto, muestra) ?: return false
                val lista = try {
                    enderezarYReducir(original, giro, ladoMaximo)
                } finally {
                    original.recycle()
                }
                try {
                    guardar(lista, salida, calidad)
                } finally {
                    lista.recycle()
                }
                return true
            } catch (_: OutOfMemoryError) {
                // En un celular con poca memoria es mejor una foto con menos detalle que ninguna.
                muestra *= 2
            }
        }
        throw IOException("No hay memoria para procesar la foto")
    }

    /** Potencia de 2 más grande que deja el lado mayor en [ladoMaximo] o más. */
    fun calcularMuestra(ancho: Int, alto: Int, ladoMaximo: Int): Int {
        var muestra = 1
        while (maxOf(ancho, alto) / (muestra * 2) >= ladoMaximo) muestra *= 2
        return muestra
    }

    private fun leer(foto: File, muestra: Int): Bitmap? = BitmapFactory.decodeFile(
        foto.path,
        BitmapFactory.Options().apply {
            inSampleSize = muestra
            inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        },
    )

    /** Un solo paso, para no tener tres imágenes en memoria. El fondo blanco reemplaza la transparencia. */
    private fun enderezarYReducir(original: Bitmap, giro: Matrix, ladoMaximo: Int): Bitmap {
        val escala = minOf(1f, ladoMaximo.toFloat() / maxOf(original.width, original.height))
        val ancho = (original.width * escala).roundToInt().coerceAtLeast(1)
        val alto = (original.height * escala).roundToInt().coerceAtLeast(1)
        // Los giros son múltiplos de 90°: si el eje X termina en vertical, se intercambian los lados.
        val ejeX = floatArrayOf(1f, 0f).also(giro::mapVectors)
        val acostada = ejeX[0].roundToInt() == 0
        val anchoFinal = if (acostada) alto else ancho
        val altoFinal = if (acostada) ancho else alto

        val matriz = Matrix().apply {
            setTranslate(-original.width / 2f, -original.height / 2f)
            postScale(ancho.toFloat() / original.width, alto.toFloat() / original.height)
            postConcat(giro)
            postTranslate(anchoFinal / 2f, altoFinal / 2f)
        }
        return Bitmap.createBitmap(anchoFinal, altoFinal, Bitmap.Config.ARGB_8888).also { lista ->
            Canvas(lista).apply {
                drawColor(Color.WHITE)
                drawBitmap(original, matriz, Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
    }

    private fun giroSegunExif(foto: File): Matrix {
        val orientacion = try {
            ExifInterface(foto.path)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return Matrix().apply {
            when (orientacion) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    setRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    setRotate(-90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
            }
        }
    }

    private fun guardar(imagen: Bitmap, salida: File, calidad: Int) {
        FileOutputStream(salida).use {
            if (!imagen.compress(Bitmap.CompressFormat.JPEG, calidad, it)) throw IOException("No se pudo crear el JPEG")
            it.fd.sync()
        }
    }
}
