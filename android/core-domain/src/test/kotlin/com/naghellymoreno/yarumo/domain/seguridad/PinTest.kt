package com.naghellymoreno.yarumo.domain.seguridad

import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class PinTest {

    @ParameterizedTest
    @ValueSource(strings = ["2580", "13579", "482915", "0012", "1235", "1212"])
    fun `acepta entre 4 y 6 dígitos`(texto: String) {
        assertEquals(texto, Pin.nuevo(texto).valorExitoso().digitos)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "258", "2580147", "25a0", "25 80", "٢٥٨٠"])
    fun `rechaza otras longitudes y otros caracteres`(texto: String) {
        assertFallo(ErrorDominio.PinFormatoInvalido, Pin.nuevo(texto))
        assertFallo(ErrorDominio.PinFormatoInvalido, Pin.escrito(texto))
    }

    @ParameterizedTest
    @ValueSource(strings = ["0000", "1111", "999999", "1234", "123456", "7890", "4321", "3210", "0987"])
    fun `rechaza dígitos iguales y secuencias`(texto: String) {
        assertFallo(ErrorDominio.PinObvio, Pin.nuevo(texto))
    }

    @Test
    fun `no muestra los dígitos al convertirlo en texto`() {
        assertFalse(Pin.nuevo("2580").valorExitoso().toString().contains("2580"))
    }
}
