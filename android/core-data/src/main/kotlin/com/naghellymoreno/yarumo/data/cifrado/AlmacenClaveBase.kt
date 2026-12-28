package com.naghellymoreno.yarumo.data.cifrado

import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.SecureRandom

/** La base existe, pero su clave se perdió o no se puede descifrar. La base queda intacta. */
class ClaveBaseNoDisponible(mensaje: String, causa: Throwable? = null) : IOException(mensaje, causa)

/**
 * Clave de la base local. Se genera una sola vez y se guarda cifrada en [archivoClave].
 *
 * Si la clave se pierde, falla: crear otra dejaría ilegibles los datos que ya existen y podría
 * ocultar cambios que aún no se han enviado (RNF-06).
 */
internal class AlmacenClaveBase(
    private val archivoClave: File,
    private val archivoBase: File,
    private val cifrador: CifradorKeystore,
) {
    /** Quien llama debe borrar el arreglo con `fill(0)` después de usarlo. */
    fun obtener(): ByteArray {
        if (!archivoClave.exists()) {
            if (archivoBase.exists()) throw ClaveBaseNoDisponible("Falta el archivo de la clave")
            crear()
        }
        // También al crearla: comprueba que se puede recuperar antes de cifrar datos con ella.
        return leer()
    }

    private fun leer(): ByteArray {
        val clave = try {
            cifrador.descifrar(archivoClave.readBytes())
        } catch (e: Exception) {
            throw ClaveBaseNoDisponible("No se pudo descifrar la clave", e)
        }
        if (clave.size != BYTES_CLAVE) throw ClaveBaseNoDisponible("La clave no tiene el tamaño esperado")
        return clave
    }

    /** Escribe en un archivo temporal y lo renombra: un corte nunca deja una clave a medias. */
    private fun crear() {
        val clave = ByteArray(BYTES_CLAVE).also(SecureRandom()::nextBytes)
        val cifrada = cifrador.cifrar(clave)
        clave.fill(0)

        val temporal = File(archivoClave.path + ".tmp")
        FileOutputStream(temporal).use {
            it.write(cifrada)
            it.fd.sync()
        }
        if (!temporal.renameTo(archivoClave)) throw IOException("No se pudo guardar la clave")
        sincronizarCarpeta()
    }

    /** Sin esto, un corte de energía podría deshacer el renombrado cuando la base ya existe. */
    private fun sincronizarCarpeta() {
        val carpeta = Os.open(archivoClave.parent, OsConstants.O_RDONLY, 0)
        try {
            Os.fsync(carpeta)
        } finally {
            Os.close(carpeta)
        }
    }

    companion object {
        const val BYTES_CLAVE = 32
    }
}
