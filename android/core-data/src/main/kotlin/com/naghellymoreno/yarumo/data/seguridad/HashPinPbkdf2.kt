package com.naghellymoreno.yarumo.data.seguridad

import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.domain.seguridad.PinProtegido
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import kotlin.time.measureTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PBKDF2-HMAC-SHA256 con sal aleatoria de 16 bytes. Viene en Android desde la API 26. */
internal class HashPinPbkdf2(private val elegirIteraciones: () -> Int) : HashPin {

    @Inject
    constructor() : this(
        CalibradorIteraciones { iteraciones ->
            measureTime { derivar("0000", ByteArray(BYTES_SAL), iteraciones) }
        }::calibrar,
    )

    override suspend fun proteger(pin: Pin): PinProtegido = withContext(Dispatchers.Default) {
        val sal = ByteArray(BYTES_SAL).also(SecureRandom()::nextBytes)
        val iteraciones = elegirIteraciones()
        PinProtegido(derivar(pin.digitos, sal, iteraciones), sal, iteraciones)
    }

    override suspend fun verificar(pin: Pin, guardado: PinProtegido): Boolean = withContext(Dispatchers.Default) {
        // `isEqual` compara en tiempo constante.
        MessageDigest.isEqual(guardado.hash, derivar(pin.digitos, guardado.sal, guardado.iteraciones))
    }

    companion object {
        const val BYTES_SAL = 16
        private const val BITS_HASH = 256

        private fun derivar(digitos: String, sal: ByteArray, iteraciones: Int): ByteArray {
            val especificacion = PBEKeySpec(digitos.toCharArray(), sal, iteraciones, BITS_HASH)
            try {
                return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).encoded
            } finally {
                especificacion.clearPassword()
            }
        }
    }
}
