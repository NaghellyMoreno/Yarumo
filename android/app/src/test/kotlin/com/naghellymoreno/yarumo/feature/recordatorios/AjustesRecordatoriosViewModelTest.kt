package com.naghellymoreno.yarumo.feature.recordatorios

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPreferencias
import com.naghellymoreno.yarumo.domain.falsos.AlmacenPreferenciasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias
import com.naghellymoreno.yarumo.feature.personas.probarFamilia
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AjustesRecordatoriosViewModelTest {
    private val preferencias = AlmacenPreferenciasEnMemoria()
    private val recordatorios = EntornoRecordatorios()
    private var concedido = false

    private fun crear() =
        AjustesRecordatoriosViewModel(preferencias, CambiarPreferencias(preferencias, recordatorios.actualizar)) { concedido }

    @Test
    fun `las dos opciones vienen desactivadas`() = probarFamilia {
        concedido = true
        crear().alTerminarCerrar().estado.test {
            assertEquals(AjustesRecordatoriosViewModel.Estado(false, false, true), expectMostRecentItem())
        }
    }

    @Test
    fun `guarda si se recuerdan los que agreguen otros`() = probarFamilia {
        val viewModel = crear().alTerminarCerrar()
        viewModel.recordarAjenos(true)
        assertTrue(preferencias.preferencias.value.recordarAjenos)
        viewModel.recordarAjenos(false)
        assertFalse(preferencias.preferencias.value.recordarAjenos)
    }

    @Test
    fun `los puntuales quedan activos si se concede el permiso`() = probarFamilia {
        val viewModel = crear().alTerminarCerrar()
        viewModel.estado.test {
            viewModel.usarPuntuales(true)
            assertFalse(expectMostRecentItem()!!.puntuales)
            concedido = true
            val antes = recordatorios.alarma.veces
            viewModel.alMostrar()
            assertTrue(expectMostRecentItem()!!.puntuales)
            // Vuelve a programar, ahora con la alarma exacta.
            assertTrue(recordatorios.alarma.veces > antes)
        }
    }

    @Test
    fun `si se niega o se revoca, la elección se descarta`() = probarFamilia {
        preferencias.preferencias.value = Preferencias(recordatoriosPuntuales = true)
        val viewModel = crear().alTerminarCerrar()
        viewModel.estado.test {
            viewModel.alMostrar()
            assertFalse(expectMostRecentItem()!!.puntuales)
            assertFalse(preferencias.preferencias.value.recordatoriosPuntuales)
        }
    }

    @Test
    fun `la guía se puede ocultar para siempre`() = probarFamilia {
        val guia = GuiaFabricanteViewModel(preferencias).alTerminarCerrar()
        assertTrue(guia.disponible.value)
        guia.noVolverAMostrar()
        assertFalse(guia.disponible.value)
        assertTrue(preferencias.preferencias.value.ocultarGuiaFabricante)
    }
}
