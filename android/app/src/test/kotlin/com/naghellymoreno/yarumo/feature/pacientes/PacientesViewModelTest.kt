package com.naghellymoreno.yarumo.feature.pacientes

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.feature.personas.EntornoFamilia
import com.naghellymoreno.yarumo.feature.personas.probarFamilia
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PacientesViewModelTest {
    private val paciente = personaFicticia(1, fechaNacimiento = LocalDate.of(1980, 6, 15), esPaciente = true)
    private val otro = personaFicticia(2, esPaciente = true)
    private val pariente = personaFicticia(3)

    private fun EntornoFamilia.viewModel() =
        PacientesViewModel(almacen, personas, reloj, elegirPaciente).alTerminarCerrar()

    @Test
    fun `muestra solo pacientes y recuerda el elegido`() = probarFamilia {
        listOf(paciente, otro, pariente).forEach { personas.guardar(it) }
        val vm = viewModel()
        vm.estado.test {
            val inicial = expectMostRecentItem()!!
            assertEquals(listOf(paciente.id, otro.id), inicial.pacientes.map { it.id })
            assertEquals(46, inicial.pacientes.first().edad)
            assertNull(inicial.elegido)

            var avisos = 0
            vm.elegir(paciente.id) { avisos++ }
            assertEquals(paciente.id, awaitItem()?.elegido?.id)
            assertEquals(1, avisos)
        }
        // Otra instancia, como al volver a abrir la app.
        viewModel().estado.test { assertEquals(paciente.id, expectMostRecentItem()?.elegido?.id) }
    }

    @Test
    fun `avisa si no se pudo elegir`() = probarFamilia {
        personas.guardar(pariente)
        val vm = viewModel()
        vm.estado.test {
            assertFalse(expectMostRecentItem()!!.errorAlElegir)
            vm.elegir(pariente.id) { error("No debe avisar que quedó elegido") }
            assertTrue(awaitItem()!!.errorAlElegir)
        }
    }
}
