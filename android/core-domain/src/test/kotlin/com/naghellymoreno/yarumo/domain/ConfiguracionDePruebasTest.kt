package com.naghellymoreno.yarumo.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Comprueba que JUnit 5 funciona en el módulo. Las pruebas reales llegan en T-11. */
class ConfiguracionDePruebasTest {

    @Test
    fun `el sistema de pruebas del dominio funciona`() {
        assertEquals(4, 2 + 2)
    }
}
