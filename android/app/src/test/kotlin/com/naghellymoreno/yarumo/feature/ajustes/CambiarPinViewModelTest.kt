package com.naghellymoreno.yarumo.feature.ajustes

import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.feature.ajustes.CambiarPinViewModel.Estado
import com.naghellymoreno.yarumo.feature.ajustes.CambiarPinViewModel.Paso
import com.naghellymoreno.yarumo.feature.bloqueo.EntornoBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.ErrorPin
import com.naghellymoreno.yarumo.feature.bloqueo.EstadoPin
import com.naghellymoreno.yarumo.feature.bloqueo.escribir
import com.naghellymoreno.yarumo.feature.bloqueo.probarBloqueo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CambiarPinViewModelTest {
    private suspend fun EntornoBloqueo.conPin(): CambiarPinViewModel {
        configurarPin("2580")
        return CambiarPinViewModel(verificarPin, cambiarPin, consultarEspera).alTerminarCerrar()
    }

    private fun CambiarPinViewModel.enviar(pin: String) {
        escribir(pin, ::agregarDigito)
        confirmar()
    }

    @Test
    fun `cambia el PIN en tres pasos`() = probarBloqueo {
        val vm = conPin()
        vm.enviar("2580")
        assertEquals(Estado(Paso.NUEVO), vm.estado.value)
        vm.enviar("1379")
        assertEquals(Estado(Paso.CONFIRMAR), vm.estado.value)
        vm.enviar("1379")
        assertEquals(Estado(Paso.LISTO), vm.estado.value)
        assertEquals(Resultado.Exito(Unit), verificarPin("1379"))
    }

    @Test
    fun `no avanza sin el PIN actual y hace esperar tras 5 errores`() = probarBloqueo {
        val vm = conPin()
        vm.enviar("9999")
        assertEquals(Estado(Paso.ACTUAL, EstadoPin(error = ErrorPin.INCORRECTO)), vm.estado.value)
        repeat(4) { vm.enviar("9999") }
        assertEquals(Estado(Paso.ACTUAL, EstadoPin(esperaSegundos = 30)), vm.estado.value)
    }

    @Test
    fun `si la confirmación no coincide vuelve a pedir el nuevo`() = probarBloqueo {
        val vm = conPin()
        vm.enviar("2580")
        vm.enviar("1379")
        vm.enviar("1378")
        assertEquals(Estado(Paso.NUEVO, EstadoPin(error = ErrorPin.NO_COINCIDE)), vm.estado.value)
        vm.enviar("4321")
        assertEquals(Estado(Paso.NUEVO, EstadoPin(error = ErrorPin.OBVIO)), vm.estado.value)
        repeat(2) { vm.enviar("1379") }
        assertEquals(Paso.LISTO, vm.estado.value.paso)
    }
}
