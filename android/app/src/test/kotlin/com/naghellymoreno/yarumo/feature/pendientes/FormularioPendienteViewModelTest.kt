package com.naghellymoreno.yarumo.feature.pendientes

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.feature.pendientes.FormularioPendienteViewModel.Campos
import com.naghellymoreno.yarumo.feature.pendientes.FormularioPendienteViewModel.Cierre
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FormularioPendienteViewModelTest {
    private val campos = Campos(
        titulo = "Control",
        tipo = TipoPendiente.CONSULTA,
        fecha = LocalDate.of(2026, 6, 20),
        hora = LocalTime.of(15, 0),
        recordatorios = setOf(Antelacion.UN_DIA_ANTES),
    )
    private val cita = Instant.parse("2026-06-20T20:00:00Z")

    @Test
    fun `crea el pendiente con sus recordatorios`() = probarPendientes {
        val formulario = formulario()
        formulario.estado.test {
            assertEquals("Persona 1 Ficticia", expectMostRecentItem().paciente)
            formulario.cambiar(campos)
            formulario.guardar()
            assertEquals(Cierre.GUARDADO, expectMostRecentItem().cierre)
        }
        val creado = pendientes.todos.single()
        assertEquals(paciente.id, creado.pacienteId)
        assertEquals(cita to false, creado.fechaHora to creado.todoElDia)
        assertEquals(setOf(Antelacion.UN_DIA_ANTES, Antelacion.A_LA_HORA), antelaciones(creado))
        assertEquals(Instant.parse("2026-06-19T20:00:00Z"), recordatorios.alarma.hora)
    }

    @Test
    fun `sin hora es de todo el día`() = probarPendientes {
        val formulario = formulario()
        formulario.cambiar(campos.copy(hora = null))
        // Las dos horas antes no aplican.
        assertEquals(listOf(Antelacion.UN_DIA_ANTES), formulario.estado.value.elegibles)
        formulario.guardar()
        assertTrue(pendientes.todos.single().todoElDia)
        // Las 18:00 del día anterior en Bogotá.
        assertEquals(Instant.parse("2026-06-19T23:00:00Z"), recordatorios.alarma.hora)
    }

    @Test
    fun `un recordatorio que dejó de verse al cambiar la fecha no se activa`() = probarPendientes {
        val formulario = formulario()
        formulario.cambiar(campos)
        formulario.cambiar(campos.copy(fecha = null))
        formulario.guardar()
        assertEquals(Cierre.GUARDADO, formulario.estado.value.cierre)
        assertEquals(emptySet<Antelacion>(), antelaciones(pendientes.todos.single()))
    }

    @Test
    fun `si fallan los recordatorios no se crea dos veces`() = probarPendientes {
        val formulario = formulario(cambiar = cambiarQueFalla())
        formulario.cambiar(campos)
        formulario.guardar()
        assertEquals(Cierre.GUARDADO_SIN_RECORDATORIOS, formulario.estado.value.cierre)
        formulario.guardar()
        assertEquals(1, pendientes.todos.size)
    }

    @Test
    fun `edita el que ya existe y reprograma su alarma`() = probarPendientes {
        val pendiente = pendienteFicticio(20, paciente.id, cita)
        pendientes.guardar(pendiente)
        detalle(pendiente).recordar(setOf(Antelacion.DOS_HORAS_ANTES))
        val formulario = formulario(pendiente, reprogramar = true)
        val leidos = formulario.estado.value.campos
        assertEquals(LocalDate.of(2026, 6, 20) to LocalTime.of(15, 0), leidos.fecha to leidos.hora)

        formulario.cambiar(leidos.copy(fecha = LocalDate.of(2026, 6, 21)))
        formulario.guardar()
        assertEquals(Instant.parse("2026-06-21T20:00:00Z"), pendientes.todos.single().fechaHora)
        assertEquals(Instant.parse("2026-06-21T18:00:00Z"), recordatorios.alarma.hora)
    }

    @Test
    fun `al cancelarlo se cancela su alarma`() = probarPendientes {
        val pendiente = pendienteFicticio(20, paciente.id, cita)
        pendientes.guardar(pendiente)
        detalle(pendiente).recordar(setOf(Antelacion.DOS_HORAS_ANTES))
        val formulario = formulario(pendiente)
        formulario.cambiar(formulario.estado.value.campos.copy(estado = EstadoPendiente.CANCELADO))
        formulario.guardar()
        assertEquals(EstadoPendiente.CANCELADO, pendientes.todos.single().estado)
        assertNull(recordatorios.alarma.hora)
    }

    @Test
    fun `señala el título que falta`() = probarPendientes {
        val formulario = formulario()
        formulario.cambiar(campos.copy(titulo = " "))
        formulario.guardar()
        assertEquals(Campo.TITULO, formulario.estado.value.error?.campo)
        assertEquals(emptyList<Any>(), pendientes.todos)
    }

    @Test
    fun `un lector no puede crear`() = probarPendientes {
        cambiarRol(Rol.LECTOR)
        val formulario = formulario()
        formulario.cambiar(campos)
        formulario.guardar()
        assertEquals(R.string.error_sin_permiso, formulario.estado.value.error?.texto)
        assertEquals(emptyList<Any>(), pendientes.todos)
    }
}
