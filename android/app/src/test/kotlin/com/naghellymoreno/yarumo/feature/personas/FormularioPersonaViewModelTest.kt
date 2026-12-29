package com.naghellymoreno.yarumo.feature.personas

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.feature.personas.FormularioPersonaViewModel.Campos
import com.naghellymoreno.yarumo.feature.personas.FormularioPersonaViewModel.ErrorFormulario
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FormularioPersonaViewModelTest {

    @Test
    fun `crea un pariente`() = probarFamilia {
        val vm = formulario()
        vm.estado.test {
            assertFalse(awaitItem().editando)
            vm.cambiar(Campos(nombres = "Ana", apellidos = "Ficticia", notas = "  "))
            assertEquals("Ana", awaitItem().campos.nombres)
            vm.guardar()
            val creada = personas.todas.single()
            assertEquals(creada.id, expectMostRecentItem().guardada)
            assertEquals("Ficticia", creada.apellidos)
            assertNull(creada.notas)
            assertFalse(creada.esPaciente)
        }
        assertTrue(accesos.todos.isEmpty())
    }

    @Test
    fun `desde el selector crea un paciente con su administrador`() = probarFamilia {
        val vm = formulario(comoPaciente = true)
        assertTrue(vm.estado.value.campos.esPaciente)
        vm.cambiar(vm.estado.value.campos.copy(nombres = "Ana"))
        vm.guardar()

        assertTrue(personas.todas.single().esPaciente)
        val acceso = accesos.todos.single()
        assertEquals(Rol.ADMINISTRADOR, acceso.rol)
        assertEquals(almacen.sesion.value?.usuarioId, acceso.usuarioId)
    }

    @Test
    fun `muestra cada validación en su campo y no guarda`() = probarFamilia {
        val hoy = reloj.hoy()
        val vm = formulario()
        val casos = listOf(
            Campos() to ErrorFormulario(R.string.error_nombres_obligatorios, Campo.NOMBRES),
            Campos(nombres = "Ana", fechaNacimiento = hoy.plusDays(1)) to
                ErrorFormulario(R.string.error_fecha_futura, Campo.FECHA_NACIMIENTO),
            Campos(nombres = "Ana", fallecido = true, fechaFallecimiento = hoy.plusDays(1)) to
                ErrorFormulario(R.string.error_fecha_futura, Campo.FECHA_FALLECIMIENTO),
            Campos(
                nombres = "Ana",
                fechaNacimiento = hoy,
                fallecido = true,
                fechaFallecimiento = hoy.minusDays(1),
            ) to ErrorFormulario(R.string.error_fallecimiento_antes, Campo.FECHA_FALLECIMIENTO),
        )
        casos.forEach { (campos, error) ->
            vm.cambiar(campos)
            assertNull(vm.estado.value.error, "Al corregir se quita el error anterior")
            vm.guardar()
            assertEquals(error, vm.estado.value.error)
            assertFalse(vm.estado.value.ocupado)
        }
        assertTrue(personas.todas.isEmpty())
    }

    @Test
    fun `después de un error se puede corregir y guardar una sola vez`() = probarFamilia {
        val vm = formulario()
        vm.guardar()
        vm.cambiar(Campos(nombres = "Ana"))
        repeat(2) { vm.guardar() }
        assertNotNull(vm.estado.value.guardada)
        assertEquals(1, personas.todas.size)
    }

    @Test
    fun `edita y convierte a un pariente en paciente`() = probarFamilia {
        val pariente = personaFicticia(1, fechaNacimiento = LocalDate.of(1950, 1, 1))
        personas.guardar(pariente)
        val vm = formulario(pariente)
        val estado = vm.estado.value
        assertTrue(estado.editando)
        assertEquals(pariente.nombres, estado.campos.nombres)
        assertEquals(pariente.fechaNacimiento, estado.campos.fechaNacimiento)

        vm.cambiar(estado.campos.copy(nombres = "Luz", esPaciente = true))
        vm.guardar()
        assertEquals(listOf(pariente.copy(nombres = "Luz", esPaciente = true)), personas.todas)
        assertEquals(pariente.id, accesos.todos.single().pacienteId)
    }

    @Test
    fun `editar a un paciente no le agrega otro acceso`() = probarFamilia {
        val paciente = personaFicticia(1, esPaciente = true)
        personas.guardar(paciente)
        val vm = formulario(paciente)
        assertTrue(vm.estado.value.yaEraPaciente)
        vm.cambiar(vm.estado.value.campos.copy(nombres = "Luz"))
        vm.guardar()
        assertEquals("Luz", personas.todas.single().nombres)
        assertTrue(accesos.todos.isEmpty())
    }

    @Test
    fun `no deja guardar si la persona no existe`() = probarFamilia {
        val vm = formulario(personaFicticia(1))
        assertEquals(ErrorFormulario(R.string.error_no_encontrado), vm.estado.value.error)
        vm.guardar()
        assertTrue(personas.todas.isEmpty())
    }
}
