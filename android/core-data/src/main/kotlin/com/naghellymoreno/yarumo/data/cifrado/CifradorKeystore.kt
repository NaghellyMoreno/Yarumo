package com.naghellymoreno.yarumo.data.cifrado

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Cifra datos pequeños. Permite probar en la JVM lo que depende del Keystore. */
internal interface Cifrador {
    fun cifrar(datos: ByteArray): ByteArray

    fun descifrar(cifrado: ByteArray): ByteArray
}

/**
 * Cifra datos pequeños con una llave AES-GCM que nunca sale del Android Keystore.
 *
 * La llave no exige huella ni PIN: la sincronización debe abrir la base en segundo plano.
 * El bloqueo de la app es otra protección (RF-13, T-13).
 */
internal class CifradorKeystore(private val alias: String) : Cifrador {

    /** Devuelve el vector de inicialización seguido del texto cifrado. */
    override fun cifrar(datos: ByteArray): ByteArray {
        val cifrador = Cipher.getInstance(TRANSFORMACION)
        cifrador.init(Cipher.ENCRYPT_MODE, llaveExistente() ?: crearLlave())
        check(cifrador.iv.size == BYTES_IV)
        return cifrador.iv + cifrador.doFinal(datos)
    }

    /** Falla si la llave ya no existe o si los datos fueron alterados. Nunca crea una llave. */
    override fun descifrar(cifrado: ByteArray): ByteArray {
        val llave = checkNotNull(llaveExistente()) { "La llave no está en el Keystore" }
        val cifrador = Cipher.getInstance(TRANSFORMACION)
        cifrador.init(Cipher.DECRYPT_MODE, llave, GCMParameterSpec(BITS_ETIQUETA, cifrado, 0, BYTES_IV))
        return cifrador.doFinal(cifrado, BYTES_IV, cifrado.size - BYTES_IV)
    }

    private fun llaveExistente(): SecretKey? =
        KeyStore.getInstance(PROVEEDOR).apply { load(null) }.getKey(alias, null) as SecretKey?

    private fun crearLlave(): SecretKey {
        val propositos = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVEEDOR)
        generador.init(
            KeyGenParameterSpec.Builder(alias, propositos)
                .setKeySize(BITS_LLAVE)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generador.generateKey()
    }

    private companion object {
        const val PROVEEDOR = "AndroidKeyStore"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val BITS_LLAVE = 256
        const val BITS_ETIQUETA = 128
        const val BYTES_IV = 12
    }
}
