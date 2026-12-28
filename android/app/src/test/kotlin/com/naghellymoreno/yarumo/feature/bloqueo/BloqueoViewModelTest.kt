package com.naghellymoreno.yarumo.feature.bloqueo

import app.cash.turbine.test
import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BloqueoViewModelTest {
    private suspend fun EntornoBloqueo.conPin(): BloqueoViewModel {
        configurarPin("2580")
        return BloqueoViewModel(verificarPin, consultarEspera, almacen, control) { hayHuella }
            .alTerminarCerrar()
            .also { it.alMostrar() }
    }

    private fun BloqueoViewModel.intentar(pin: String) {
        escribir(pin, ::agregarDigito)
        confirmar()
    }

    @Test
    fun `el indicador sigue los dígitos escritos y borrados`() = probarBloqueo {
        val vm = conPin()
        vm.estado.test {
            assertEquals(0, awaitItem().pin.digitos)
            vm.agregarDigito(2)
            assertEquals(1, awaitItem().pin.digitos)
            vm.agregarDigito(5)
            assertEquals(2, awaitItem().pin.digitos)
            vm.borrarDigito()
            assertEquals(1, awaitItem().pin.digitos)
        }
    }

    @Test
    fun `solo deja confirmar desde 4 dígitos y no pasa de 6`() = probarBloqueo {
        val vm = conPin()
        escribir("258", vm::agregarDigito)
        assertFalse(vm.estado.value.pin.puedeConfirmar)
        escribir("01379", vm::agregarDigito)
        assertTrue(vm.estado.value.pin.puedeConfirmar)
        assertEquals(6, vm.estado.value.pin.digitos)
    }

    @Test
    fun `el PIN correcto desbloquea`() = probarBloqueo {
        val vm = conPin()
        control.estado.test {
            assertEquals(EstadoBloqueo.BLOQUEADA, awaitItem())
            vm.intentar("2580")
            assertEquals(EstadoBloqueo.DESBLOQUEADA, awaitItem())
        }
        assertEquals(0, vm.estado.value.pin.digitos)
    }

    @Test
    fun `un PIN incorrecto avisa, limpia los dígitos y sigue bloqueada`() = probarBloqueo {
        val vm = conPin()
        vm.intentar("9999")
        assertEquals(EstadoPin(error = ErrorPin.INCORRECTO), vm.estado.value.pin)
        assertEquals(EstadoBloqueo.BLOQUEADA, control.estado.value)
    }

    @Test
    fun `tras 5 errores cuenta 30 segundos sin aceptar dígitos`() = probarBloqueo {
        val vm = conPin()
        repeat(5) { vm.intentar("9999") }
        assertEquals(30, vm.estado.value.pin.esperaSegundos)

        vm.intentar("2580")
        assertEquals(0, vm.estado.value.pin.digitos)
        assertEquals(EstadoBloqueo.BLOQUEADA, control.estado.value)

        repeat(29) { avanzar(1.seconds) }
        assertEquals(1, vm.estado.value.pin.esperaSegundos)
        avanzar(1.seconds)
        assertEquals(0, vm.estado.value.pin.esperaSegundos)
        vm.intentar("2580")
        assertEquals(EstadoBloqueo.DESBLOQUEADA, control.estado.value)
    }

    @Test
    fun `la huella se ofrece solo si está activa y disponible`() = probarBloqueo {
        val vm = conPin()
        assertFalse(vm.estado.value.puedeUsarHuella)
        vm.desbloquearConHuella()
        assertEquals(EstadoBloqueo.BLOQUEADA, control.estado.value)

        activarHuella()
        vm.alMostrar()
        assertTrue(vm.estado.value.puedeUsarHuella)
        hayHuella = false
        vm.alMostrar()
        assertFalse(vm.estado.value.puedeUsarHuella)
    }

    @Test
    fun `la huella desbloquea`() = probarBloqueo {
        val vm = conPin()
        activarHuella()
        vm.alMostrar()
        vm.desbloquearConHuella()
        assertEquals(EstadoBloqueo.DESBLOQUEADA, control.estado.value)
    }

    @Test
    fun `al salir de la pantalla no quedan dígitos`() = probarBloqueo {
        val vm = conPin()
        escribir("258", vm::agregarDigito)
        vm.alOcultar()
        assertEquals(0, vm.estado.value.pin.digitos)
    }
}
