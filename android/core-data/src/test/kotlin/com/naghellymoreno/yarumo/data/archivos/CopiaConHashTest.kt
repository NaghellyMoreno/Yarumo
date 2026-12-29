package com.naghellymoreno.yarumo.data.archivos

import java.io.ByteArrayOutputStream
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CopiaConHashTest {

    @Test
    fun `calcula el sha256 conocido de abc`() {
        val copia = CopiaConHash.medir("abc".byteInputStream())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", copia.sha256)
        assertEquals(3, copia.tamanoBytes)
    }

    @Test
    fun `calcula el sha256 de un archivo vacío`() {
        val copia = CopiaConHash.medir(ByteArray(0).inputStream())
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", copia.sha256)
        assertEquals(0, copia.tamanoBytes)
    }

    @Test
    fun `copia varios bloques sin cambiar nada`() {
        val original = Random(1).nextBytes(200_000)
        val salida = ByteArrayOutputStream()
        val copia = CopiaConHash.copiar(original.inputStream(), salida, 200_000)
        assertArrayEquals(original, salida.toByteArray())
        assertEquals(CopiaConHash.medir(original.inputStream()), copia)
    }

    @Test
    fun `corta la copia al pasar del límite`() {
        val salida = ByteArrayOutputStream()
        assertNull(CopiaConHash.copiar(ByteArray(200_001).inputStream(), salida, 200_000))
        assertTrue(salida.size() <= 200_000)
    }

    @Test
    fun `se puede cancelar entre bloques`() {
        var bloques = 0
        assertThrows(IllegalStateException::class.java) {
            CopiaConHash.copiar(ByteArray(500_000).inputStream(), ByteArrayOutputStream(), 500_000) {
                check(++bloques < 3)
            }
        }
    }
}
