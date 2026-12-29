package com.naghellymoreno.yarumo.feature.personas

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PersonasViewModelTest {

    @Test
    fun `filtra pacientes y parientes`() = probarFamilia {
        val paciente = personaFicticia(1, esPaciente = true)
        val pariente = personaFicticia(2)
        listOf(paciente, pariente).forEach { personas.guardar(it) }
        val vm = PersonasViewModel(almacen, personas, reloj).alTerminarCerrar()

        vm.estado.test {
            assertEquals(listOf(paciente.id, pariente.id), expectMostRecentItem()?.personas?.map { it.id })
            vm.filtrar(FiltroPersonas.PACIENTES)
            assertEquals(listOf(paciente.id), awaitItem()?.personas?.map { it.id })
            vm.filtrar(FiltroPersonas.PARIENTES)
            assertEquals(listOf(pariente.id), awaitItem()?.personas?.map { it.id })
        }
    }
}
