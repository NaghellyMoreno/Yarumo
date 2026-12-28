package com.naghellymoreno.yarumo.feature.bloqueo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrearPinViewModelTest {
    private fun EntornoBloqueo.viewModel() =
        CrearPinViewModel(configurarPin, activarHuella, control) { hayHuella }.alTerminarCerrar()

    private fun CrearPinViewModel.enviar(pin: String) {
        escribir(pin, ::agregarDigito)
        confirmar()
    }

    @Test
    fun `crea el PIN al confirmarlo y ofrece la huella`() = probarBloqueo {
        val vm = viewModel()
        vm.enviar("2580")
        assertTrue(vm.estado.value.confirmando)
        assertNull(almacen.estado.value.pin)
        vm.enviar("2580")
        assertEquals(EstadoBloqueo.OFRECER_HUELLA, control.estado.value)

        vm.activarHuella()
        assertTrue(almacen.estado.value.huellaActiva)
        assertEquals(EstadoBloqueo.DESBLOQUEADA, control.estado.value)
    }

    @Test
    fun `se puede omitir la huella`() = probarBloqueo {
        val vm = viewModel()
        repeat(2) { vm.enviar("2580") }
        vm.omitirHuella()
        assertFalse(almacen.estado.value.huellaActiva)
        assertEquals(EstadoBloqueo.DESBLOQUEADA, control.estado.value)
    }

    @Test
    fun `sin lector de huella entra de una vez`() = probarBloqueo {
        hayHuella = false
        val vm = viewModel()
        repeat(2) { vm.enviar("2580") }
        assertEquals(EstadoBloqueo.DESBLOQUEADA, control.estado.value)
    }

    @Test
    fun `si no coinciden vuelve a empezar`() = probarBloqueo {
        val vm = viewModel()
        vm.enviar("2580")
        vm.enviar("2581")
        assertEquals(CrearPinViewModel.Estado(pin = EstadoPin(error = ErrorPin.NO_COINCIDE)), vm.estado.value)
        assertEquals(EstadoBloqueo.SIN_PIN, control.estado.value)
    }

    @Test
    fun `rechaza un PIN obvio antes de confirmarlo`() = probarBloqueo {
        val vm = viewModel()
        vm.enviar("1234")
        assertEquals(CrearPinViewModel.Estado(pin = EstadoPin(error = ErrorPin.OBVIO)), vm.estado.value)
    }
}
