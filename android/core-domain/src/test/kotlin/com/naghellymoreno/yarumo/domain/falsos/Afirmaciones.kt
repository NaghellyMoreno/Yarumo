package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import org.junit.jupiter.api.Assertions.assertEquals

fun assertFallo(esperado: ErrorDominio, resultado: Resultado<*>) =
    assertEquals(Resultado.Fallo(esperado), resultado)

fun <T> Resultado<T>.valorExitoso(): T = when (this) {
    is Resultado.Exito -> valor
    is Resultado.Fallo -> throw AssertionError("Se esperaba éxito y falló con $error")
}
