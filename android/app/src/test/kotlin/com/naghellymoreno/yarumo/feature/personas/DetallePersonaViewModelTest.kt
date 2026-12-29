package com.naghellymoreno.yarumo.feature.personas

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.feature.personas.DetallePersonaViewModel.Aviso
import com.naghellymoreno.yarumo.feature.personas.DetallePersonaViewModel.Estado
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DetallePersonaViewModelTest {
    private val hijo = personaFicticia(1, fechaNacimiento = LocalDate.of(1980, 1, 1), esPaciente = true)
    private val madre = personaFicticia(2, fechaNacimiento = LocalDate.of(1950, 1, 1))
    private val abuela = personaFicticia(3, fechaNacimiento = LocalDate.of(1920, 1, 1))
    private val otra = personaFicticia(4)
    private val menor = personaFicticia(5, fechaNacimiento = LocalDate.of(2000, 1, 1))

    private fun probar(prueba: suspend EntornoFamilia.() -> Unit) = probarFamilia {
        listOf(hijo, madre, abuela, otra, menor).forEach { personas.guardar(it) }
        prueba()
    }

    private fun ReceiveTurbine<Estado>.detalle() = expectMostRecentItem() as Estado.Detalle

    @Test
    fun `vincula un progenitor y se ve desde las dos personas`() = probar {
        val vm = detalle(hijo)
        vm.estado.test {
            assertTrue(detalle().progenitores.isEmpty())
            vm.vincular(TipoVinculo.PROGENITOR_BIOLOGICO, madre.id)
            val actual = detalle()
            assertEquals(listOf(madre.id to TipoFiliacion.BIOLOGICA), actual.progenitores.map { it.persona.id to it.tipo })
            assertNull(actual.aviso)
        }
        detalle(madre).estado.test {
            assertEquals(listOf(hijo.id), detalle().hijos.map { it.id })
        }
    }

    @Test
    fun `explica el ciclo y no lo guarda`() = probar {
        detalle(hijo).vincular(TipoVinculo.PROGENITOR_BIOLOGICO, madre.id)
        detalle(madre).vincular(TipoVinculo.PROGENITOR_BIOLOGICO, abuela.id)
        val vm = detalle(abuela)
        vm.estado.test {
            vm.vincular(TipoVinculo.PROGENITOR_BIOLOGICO, hijo.id)
            assertEquals(Aviso(R.string.error_ciclo), detalle().aviso)
            vm.cerrarAviso()
            assertNull(detalle().aviso)
        }
        assertEquals(2, filiaciones.todas.size)
    }

    @Test
    fun `explica que ya tiene dos progenitores biológicos y admite uno adoptivo`() = probar {
        val vm = detalle(hijo)
        vm.estado.test {
            vm.vincular(TipoVinculo.PROGENITOR_BIOLOGICO, madre.id)
            vm.vincular(TipoVinculo.PROGENITOR_BIOLOGICO, otra.id)
            vm.vincular(TipoVinculo.PROGENITOR_BIOLOGICO, abuela.id)
            assertEquals(Aviso(R.string.error_maximo_progenitores), detalle().aviso)
            vm.vincular(TipoVinculo.PROGENITOR_ADOPTIVO, abuela.id)
            val actual = detalle()
            assertNull(actual.aviso)
            assertEquals(3, actual.progenitores.size)
        }
    }

    @Test
    fun `explica que el progenitor es menor que el hijo`() = probar {
        val vm = detalle(hijo)
        vm.estado.test {
            vm.vincular(TipoVinculo.PROGENITOR_BIOLOGICO, menor.id)
            assertEquals(Aviso(R.string.error_progenitor_no_es_mayor), detalle().aviso)
        }
        assertTrue(filiaciones.todas.isEmpty())
    }

    @Test
    fun `vincula a la persona creada en el momento una sola vez`() = probar {
        val vm = detalle(hijo)
        vm.estado.test {
            vm.esperarPersonaNueva(TipoVinculo.PROGENITOR_ADOPTIVO)
            repeat(2) { vm.alCrearPersona(madre.id) }
            val actual = detalle()
            assertEquals(listOf(TipoFiliacion.ADOPTIVA), actual.progenitores.map { it.tipo })
            assertNull(actual.aviso)
        }
    }

    @Test
    fun `avisa que la persona nueva quedó guardada si no se pudo vincular`() = probar {
        val vm = detalle(hijo)
        vm.estado.test {
            vm.esperarPersonaNueva(TipoVinculo.PROGENITOR_BIOLOGICO)
            vm.alCrearPersona(menor.id)
            assertEquals(Aviso(R.string.error_progenitor_no_es_mayor, "Persona 5 Ficticia"), detalle().aviso)
        }
    }

    @Test
    fun `registra la pareja y rechaza repetirla`() = probar {
        val vm = detalle(hijo)
        vm.estado.test {
            vm.vincular(TipoVinculo.PAREJA, otra.id)
            assertEquals(listOf(otra.id), detalle().parejas.map { it.id })
            vm.vincular(TipoVinculo.PAREJA, otra.id)
            assertEquals(Aviso(R.string.error_pareja_repetida), detalle().aviso)
        }
        detalle(otra).estado.test {
            assertEquals(listOf(hijo.id), detalle().parejas.map { it.id })
        }
    }

    @Test
    fun `avisa si la persona no existe`() = probar {
        detalle(personaFicticia(9)).estado.test {
            assertEquals(Estado.NoExiste, expectMostRecentItem())
        }
    }
}
