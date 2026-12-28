package com.naghellymoreno.yarumo.data.seguridad

import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.domain.seguridad.PinProtegido
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HashPinPbkdf2Test {
    private val hashPin = HashPinPbkdf2(elegirIteraciones = { 1_000 })
    private val pin = pin("2580")

    private fun pin(texto: String) = (Pin.nuevo(texto) as Resultado.Exito).valor

    @Test
    fun `el mismo PIN verifica y otro no`() = runTest {
        val guardado = hashPin.proteger(pin)
        assertTrue(hashPin.verificar(pin, guardado))
        assertFalse(hashPin.verificar(pin("2581"), guardado))
        assertFalse(hashPin.verificar(pin("25800"), guardado))
    }

    @Test
    fun `dos hashes del mismo PIN son distintos por la sal`() = runTest {
        val uno = hashPin.proteger(pin)
        val otro = hashPin.proteger(pin)
        assertEquals(16, uno.sal.size)
        assertEquals(32, uno.hash.size)
        assertFalse(uno.sal.contentEquals(otro.sal))
        assertFalse(uno.hash.contentEquals(otro.hash))
    }

    @Test
    fun `verifica con las iteraciones guardadas aunque la calibración cambie`() = runTest {
        val guardado = hashPin.proteger(pin)
        assertEquals(1_000, guardado.iteraciones)
        assertTrue(HashPinPbkdf2(elegirIteraciones = { 2_000 }).verificar(pin, guardado))
    }

    @Test
    fun `usa PBKDF2 con HMAC-SHA256`() = runTest {
        val sal = "salt".toByteArray()
        val esperado = pbkdf2ConHmac("2580".toByteArray(), sal, 4096)
        assertTrue(hashPin.verificar(pin, PinProtegido(esperado, sal, 4096)))
    }

    /** Primer bloque de PBKDF2 (RFC 8018) escrito a mano, para no comparar la clase consigo misma. */
    private fun pbkdf2ConHmac(clave: ByteArray, sal: ByteArray, iteraciones: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(clave, "HmacSHA256"))
        var bloque = mac.doFinal(sal + byteArrayOf(0, 0, 0, 1))
        val resultado = bloque.copyOf()
        repeat(iteraciones - 1) {
            bloque = mac.doFinal(bloque)
            for (i in resultado.indices) resultado[i] = (resultado[i].toInt() xor bloque[i].toInt()).toByte()
        }
        return resultado
    }
}
