package com.naghellymoreno.yarumo.data.cifrado

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Abre la base con SQLCipher. Pide la clave en el primer acceso y no al construir la base, porque
 * Hilt la construye en el hilo principal y el Keystore puede tardar (RNF-04).
 */
internal class FabricaBaseCifrada(
    private val obtenerClave: () -> ByteArray,
) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper =
        AperturaDiferida(configuration)

    private inner class AperturaDiferida(
        private val configuracion: SupportSQLiteOpenHelper.Configuration,
    ) : SupportSQLiteOpenHelper {
        private var wal = false

        private val perezoso = lazy {
            System.loadLibrary("sqlcipher")
            val clave = obtenerClave()
            val literal = claveLiteral(clave)
            clave.fill(0)
            // SQLCipher conserva este arreglo: lo necesita para abrir cada conexión.
            SupportOpenHelperFactory(literal, null, wal).create(configuracion)
        }

        override val databaseName: String? get() = configuracion.name
        override val writableDatabase: SupportSQLiteDatabase get() = perezoso.value.writableDatabase
        override val readableDatabase: SupportSQLiteDatabase get() = perezoso.value.readableDatabase

        override fun setWriteAheadLoggingEnabled(enabled: Boolean) {
            wal = enabled
            if (perezoso.isInitialized()) perezoso.value.setWriteAheadLoggingEnabled(enabled)
        }

        override fun close() {
            if (perezoso.isInitialized()) perezoso.value.close()
        }
    }
}

/**
 * Formato `x'<hexadecimal>'`: SQLCipher usa los 32 bytes tal cual. Con una clave ya aleatoria,
 * derivarla con PBKDF2 solo haría más lento el arranque.
 */
internal fun claveLiteral(clave: ByteArray): ByteArray {
    val hexadecimal = "0123456789abcdef"
    val literal = ByteArray(clave.size * 2 + 3)
    literal[0] = 'x'.code.toByte()
    literal[1] = '\''.code.toByte()
    clave.forEachIndexed { i, byte ->
        literal[2 + i * 2] = hexadecimal[(byte.toInt() shr 4) and 0xF].code.toByte()
        literal[3 + i * 2] = hexadecimal[byte.toInt() and 0xF].code.toByte()
    }
    literal[literal.lastIndex] = '\''.code.toByte()
    return literal
}
