package com.naghellymoreno.yarumo.feature.pendientes

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.pendientes.DetallePendienteViewModel.Estado
import com.naghellymoreno.yarumo.feature.recordatorios.AccionPendiente
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DetallePendienteViewModelTest {
    private val cita = Instant.parse("2026-06-20T20:00:00Z")

    @Test
    fun `muestra de quién es, aunque no sea el paciente elegido`() = probarPendientes {
        val pendiente = pendienteFicticio(20, otroPaciente.id, cita)
        pendientes.guardar(pendiente)
        detalle(pendiente).estado.test {
            val detalle = expectMostRecentItem() as Estado.Detalle
            assertEquals("Persona 2 Ficticia", detalle.paciente)
            assertEquals("Cardiología", detalle.especialidad)
            assertEquals(listOf(Antelacion.UN_DIA_ANTES, Antelacion.DOS_HORAS_ANTES), detalle.elegibles)
        }
    }

    @Test
    fun `un lector activa y quita recordatorios, pero no cambia el pendiente`() = probarPendientes {
        val pendiente = pendienteFicticio(20, paciente.id, cita)
        pendientes.guardar(pendiente)
        cambiarRol(Rol.LECTOR)
        val viewModel = detalle(pendiente)
        viewModel.estado.test {
            assertFalse((expectMostRecentItem() as Estado.Detalle).puedeEditar)

            viewModel.recordar(setOf(Antelacion.DOS_HORAS_ANTES))
            assertEquals(
                setOf(Antelacion.DOS_HORAS_ANTES, Antelacion.A_LA_HORA),
                (expectMostRecentItem() as Estado.Detalle).activas,
            )
            assertEquals(Instant.parse("2026-06-20T18:00:00Z"), recordatorios.alarma.hora)
            assertNull(viewModel.error.value)

            viewModel.recordar(emptySet())
            assertEquals(emptySet<Antelacion>(), (expectMostRecentItem() as Estado.Detalle).activas)
            assertNull(recordatorios.alarma.hora)

            viewModel.marcarRealizado()
            assertEquals(R.string.error_sin_permiso, viewModel.error.value)
            assertEquals(listOf(pendiente), pendientes.todos)
        }
    }

    @Test
    fun `al marcarlo como realizado se cancela su alarma`() = probarPendientes {
        val pendiente = pendienteFicticio(20, paciente.id, cita)
        pendientes.guardar(pendiente)
        val viewModel = detalle(pendiente)
        viewModel.estado.test {
            viewModel.recordar(setOf(Antelacion.UN_DIA_ANTES))
            viewModel.marcarRealizado()
            assertEquals(EstadoPendiente.REALIZADO, (expectMostRecentItem() as Estado.Detalle).pendiente.estado)
            assertNull(recordatorios.alarma.hora)
        }
    }

    @Test
    fun `el botón de la notificación se atiende una vez y no cambia nada solo`() = probarPendientes {
        val pendiente = pendienteFicticio(20, paciente.id, cita)
        pendientes.guardar(pendiente)
        val viewModel = detalle(pendiente, AccionPendiente.REALIZAR.name)
        assertEquals(AccionPendiente.REALIZAR.name, viewModel.accion.value)
        assertEquals(listOf(pendiente), pendientes.todos)
        viewModel.alAtenderAccion()
        assertNull(viewModel.accion.value)
    }

    @Test
    fun `avisa si el pendiente no existe`() = probarPendientes {
        detalle(pendienteFicticio(99, paciente.id)).estado.test {
            assertEquals(Estado.NoExiste, expectMostRecentItem())
        }
    }
}
