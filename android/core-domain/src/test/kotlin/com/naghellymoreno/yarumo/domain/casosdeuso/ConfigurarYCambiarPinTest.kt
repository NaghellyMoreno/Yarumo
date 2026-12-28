package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.AlmacenSeguridadEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.HashPinFalso
import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ConfigurarYCambiarPinTest {
    private val almacen = AlmacenSeguridadEnMemoria()
    private val hash = HashPinFalso()
    private val configurar = ConfigurarPin(almacen, hash)
    private val verificar = VerificarPin(almacen, hash, PoliticaIntentos(RelojFalso()))
    private val cambiar = CambiarPin(almacen, hash, verificar)

    @Test
    fun `crea el primer PIN`() = runTest {
        configurar("2580").valorExitoso()
        verificar("2580").valorExitoso()
    }

    @Test
    fun `no crea un PIN inválido u obvio`() = runTest {
        assertFallo(ErrorDominio.PinFormatoInvalido, configurar("258"))
        assertFallo(ErrorDominio.PinObvio, configurar("1234"))
        assertNull(almacen.estado.value.pin)
    }

    @Test
    fun `configurar no reemplaza un PIN que ya existe`() = runTest {
        configurar("2580").valorExitoso()
        assertFallo(ErrorDominio.PinYaConfigurado, configurar("1379"))
        verificar("2580").valorExitoso()
    }

    @Test
    fun `cambia el PIN con el actual correcto`() = runTest {
        configurar("2580").valorExitoso()
        cambiar("2580", "137913").valorExitoso()
        verificar("137913").valorExitoso()
        assertFallo(ErrorDominio.PinIncorrecto, verificar("2580"))
    }

    @Test
    fun `no cambia el PIN si el actual es incorrecto, y cuenta el error`() = runTest {
        configurar("2580").valorExitoso()
        repeat(4) { assertFallo(ErrorDominio.PinIncorrecto, cambiar("9999", "1379")) }
        assertFallo(ErrorDominio.EsperaPorIntentos(30.seconds), cambiar("9999", "1379"))
        assertEquals(5, almacen.estado.value.intentosFallidos)
    }

    @Test
    fun `un PIN nuevo inválido no gasta un intento`() = runTest {
        configurar("2580").valorExitoso()
        assertFallo(ErrorDominio.PinObvio, cambiar("9999", "0000"))
        assertEquals(0, almacen.estado.value.intentosFallidos)
    }
}
