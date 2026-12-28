package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.AlmacenSeguridadEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.HashPinFalso
import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.domain.seguridad.PinProtegido
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VerificarPinTest {
    private val reloj = RelojFalso()
    private val almacen = AlmacenSeguridadEnMemoria()
    private val hash = HashPinFalso()
    private val politica = PoliticaIntentos(reloj)
    private val verificar = VerificarPin(almacen, hash, politica)
    private val consultarEspera = ConsultarEspera(almacen, politica)

    private suspend fun crearPin() = ConfigurarPin(almacen, hash)("2580").valorExitoso()

    private suspend fun fallar(veces: Int) = repeat(veces) { verificar("9999") }

    @Test
    fun `acepta el PIN correcto y reinicia los errores`() = runTest {
        crearPin()
        fallar(3)
        verificar("2580").valorExitoso()
        assertEquals(0, almacen.estado.value.intentosFallidos)
    }

    @Test
    fun `cuenta los errores y hace esperar desde el quinto`() = runTest {
        crearPin()
        repeat(4) { assertFallo(ErrorDominio.PinIncorrecto, verificar("9999")) }
        assertFallo(ErrorDominio.EsperaPorIntentos(30.seconds), verificar("9999"))
    }

    @Test
    fun `durante la espera ni siquiera compara el PIN correcto`() = runTest {
        crearPin()
        fallar(5)
        reloj.avanzar(10.seconds)
        assertFallo(ErrorDominio.EsperaPorIntentos(20.seconds), verificar("2580"))
        assertEquals(5, hash.verificaciones)
        assertEquals(5, almacen.estado.value.intentosFallidos)
    }

    @Test
    fun `después de la espera acepta el PIN o alarga la siguiente`() = runTest {
        crearPin()
        fallar(5)
        reloj.avanzar(30.seconds)
        assertFallo(ErrorDominio.EsperaPorIntentos(1.minutes), verificar("9999"))
        reloj.avanzar(1.minutes)
        verificar("2580").valorExitoso()
        assertEquals(Duration.ZERO, consultarEspera())
    }

    @Test
    fun `el error queda guardado antes de comparar`() = runTest {
        crearPin()
        var intentosAlComparar = 0
        val hashQueObserva = object : HashPin by hash {
            override suspend fun verificar(pin: Pin, guardado: PinProtegido): Boolean {
                intentosAlComparar = almacen.estado.value.intentosFallidos
                return hash.verificar(pin, guardado)
            }
        }
        VerificarPin(almacen, hashQueObserva, politica)("2580").valorExitoso()
        assertEquals(1, intentosAlComparar)
    }

    @Test
    fun `consultar la espera tras un reinicio la guarda de nuevo completa`() = runTest {
        crearPin()
        fallar(5)
        reloj.avanzar(20.seconds)
        reloj.reiniciarCelular()
        assertEquals(30.seconds, consultarEspera())
        reloj.avanzar(10.seconds)
        assertEquals(20.seconds, consultarEspera())
    }

    @Test
    fun `los textos sin formato de PIN no cuentan como intento`() = runTest {
        crearPin()
        assertFallo(ErrorDominio.PinFormatoInvalido, verificar("25"))
        assertEquals(0, almacen.estado.value.intentosFallidos)
    }

    @Test
    fun `sin PIN creado nunca desbloquea`() = runTest {
        assertFallo(ErrorDominio.PinNoConfigurado, verificar("2580"))
        assertEquals(0, almacen.estado.value.intentosFallidos)
    }
}
