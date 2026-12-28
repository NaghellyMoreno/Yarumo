package com.naghellymoreno.yarumo.feature.ajustes

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarTiempoBloqueo
import com.naghellymoreno.yarumo.domain.casosdeuso.DesactivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.PermitirCapturas
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.probarBloqueo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AjustesViewModelTest {

    @Test
    fun `muestra y guarda cada ajuste`() = probarBloqueo {
        configurarPin("2580")
        val vm = AjustesViewModel(
            almacen,
            activarHuella,
            DesactivarHuella(almacen),
            CambiarTiempoBloqueo(almacen),
            PermitirCapturas(almacen),
        ) { hayHuella }.alTerminarCerrar()

        vm.estado.test {
            var esperado = AjustesViewModel.Estado(true, false, TiempoBloqueo.CINCO_MINUTOS, false)
            assertEquals(esperado, expectMostRecentItem())
            vm.activarHuella()
            esperado = esperado.copy(huellaActiva = true)
            assertEquals(esperado, awaitItem())
            vm.desactivarHuella()
            esperado = esperado.copy(huellaActiva = false)
            assertEquals(esperado, awaitItem())
            vm.cambiarTiempo(TiempoBloqueo.UN_MINUTO)
            esperado = esperado.copy(tiempoBloqueo = TiempoBloqueo.UN_MINUTO)
            assertEquals(esperado, awaitItem())
            vm.permitirCapturas(true)
            esperado = esperado.copy(permitirCapturas = true)
            assertEquals(esperado, awaitItem())
            hayHuella = false
            vm.alMostrar()
            assertEquals(esperado.copy(huellaDisponible = false), awaitItem())
        }
    }
}
