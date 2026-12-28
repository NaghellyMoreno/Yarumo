package com.naghellymoreno.yarumo.domain.seguridad

/** Lo único que se guarda del PIN. No es `data class` para que el hash no salga en un registro. */
class PinProtegido(
    val hash: ByteArray,
    val sal: ByteArray,
    val iteraciones: Int,
)

/** Convierte el PIN en un hash lento con sal, y lo compara en tiempo constante. */
interface HashPin {
    suspend fun proteger(pin: Pin): PinProtegido

    suspend fun verificar(pin: Pin, guardado: PinProtegido): Boolean
}
