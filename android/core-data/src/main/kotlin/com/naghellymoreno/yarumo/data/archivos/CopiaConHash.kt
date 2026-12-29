package com.naghellymoreno.yarumo.data.archivos

import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest

/** Copia por bloques, sin cargar el archivo en memoria, y calcula el sha256 de lo copiado. */
internal object CopiaConHash {
    data class Copia(val tamanoBytes: Long, val sha256: String)

    /**
     * Devuelve `null` si la entrada pasa de [maximoBytes]: la copia se corta ahí, aunque la otra
     * app haya informado un tamaño menor. [alAvanzar] se llama en cada bloque y puede cancelar.
     */
    fun copiar(
        entrada: InputStream,
        salida: OutputStream,
        maximoBytes: Long,
        alAvanzar: () -> Unit = {},
    ): Copia? {
        val resumen = MessageDigest.getInstance("SHA-256")
        val conResumen = DigestInputStream(entrada, resumen)
        val bloque = ByteArray(TAMANO_BLOQUE)
        var total = 0L
        while (true) {
            alAvanzar()
            val leidos = conResumen.read(bloque)
            if (leidos < 0) break
            total += leidos
            if (total > maximoBytes) return null
            salida.write(bloque, 0, leidos)
        }
        return Copia(total, resumen.digest().joinToString("") { "%02x".format(it) })
    }

    /** Tamaño y sha256 de un archivo que ya está en la app. */
    fun medir(entrada: InputStream, alAvanzar: () -> Unit = {}): Copia =
        checkNotNull(copiar(entrada, SinSalida, Long.MAX_VALUE, alAvanzar))

    /** `OutputStream.nullOutputStream()` no existe en Android 8. */
    private object SinSalida : OutputStream() {
        override fun write(b: Int) = Unit

        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }

    private const val TAMANO_BLOQUE = 64 * 1024
}
