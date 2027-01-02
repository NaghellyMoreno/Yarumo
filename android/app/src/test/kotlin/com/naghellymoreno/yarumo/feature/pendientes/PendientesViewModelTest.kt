package com.naghellymoreno.yarumo.feature.pendientes

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PendientesViewModelTest {
    private val ayer = Instant.parse("2026-06-14T15:00:00Z")
    private val masTarde = Instant.parse("2026-06-15T20:00:00Z")
    private val manana = Instant.parse("2026-06-16T15:00:00Z")

    private fun List<Pendiente>.titulos() = map { it.titulo }

    @Test
    fun `agrupa los del paciente elegido`() = probarPendientes {
        pendientes.guardar(pendienteFicticio(20, paciente.id, ayer))
        pendientes.guardar(pendienteFicticio(21, paciente.id, masTarde))
        pendientes.guardar(pendienteFicticio(22, paciente.id, manana))
        pendientes.guardar(pendienteFicticio(23, paciente.id, ayer, EstadoPendiente.REALIZADO))
        pendientes.guardar(pendienteFicticio(24, otroPaciente.id, masTarde))
        lista().estado.test {
            val grupos = expectMostRecentItem()!!.grupos
            assertEquals(listOf("Pendiente 20"), grupos.vencidos.titulos())
            assertEquals(listOf("Pendiente 21"), grupos.hoy.titulos())
            assertEquals(listOf("Pendiente 22"), grupos.proximos.titulos())
            assertEquals(listOf("Pendiente 23"), grupos.realizados.titulos())
        }
    }

    @Test
    fun `filtra por tipo y especialidad`() = probarPendientes {
        pendientes.guardar(pendienteFicticio(20, paciente.id, manana))
        pendientes.guardar(pendienteFicticio(21, paciente.id, manana).copy(tipo = TipoPendiente.EXAMEN))
        pendientes.guardar(pendienteFicticio(22, paciente.id, manana, especialidadId = NEUROLOGIA))
        val lista = lista()
        lista.estado.test {
            lista.filtrar(FiltroPendientes(tipos = setOf(TipoPendiente.CITA)))
            assertEquals(listOf("Pendiente 20", "Pendiente 22"), expectMostRecentItem()!!.grupos.proximos.titulos())
            lista.filtrar(FiltroPendientes(setOf(TipoPendiente.CITA), setOf(CARDIOLOGIA)))
            assertEquals(listOf("Pendiente 20"), expectMostRecentItem()!!.grupos.proximos.titulos())
        }
    }

    @Test
    fun `los cancelados solo se ven al pedirlos`() = probarPendientes {
        pendientes.guardar(pendienteFicticio(20, paciente.id, manana, EstadoPendiente.CANCELADO))
        val lista = lista()
        lista.estado.test {
            assertEquals(emptyList<String>(), expectMostRecentItem()!!.grupos.cancelados.titulos())
            lista.filtrar(FiltroPendientes(conCancelados = true))
            assertEquals(listOf("Pendiente 20"), expectMostRecentItem()!!.grupos.cancelados.titulos())
        }
    }

    @Test
    fun `el calendario marca solo lo que falta por hacer`() = probarPendientes {
        pendientes.guardar(pendienteFicticio(20, paciente.id, ayer))
        pendientes.guardar(pendienteFicticio(21, paciente.id, manana, EstadoPendiente.REALIZADO))
        pendientes.guardar(pendienteFicticio(22, paciente.id))
        // Las 9 p. m. en Bogotá ya son otro día en UTC.
        pendientes.guardar(pendienteFicticio(23, paciente.id, Instant.parse("2026-06-18T02:00:00Z")))
        lista().estado.test {
            assertEquals(
                mapOf(
                    LocalDate.of(2026, 6, 14) to listOf("Pendiente 20"),
                    LocalDate.of(2026, 6, 17) to listOf("Pendiente 23"),
                ),
                expectMostRecentItem()!!.porDia.mapValues { it.value.titulos() },
            )
        }
    }

    @Test
    fun `marca un vencido como realizado`() = probarPendientes {
        val vencido = pendienteFicticio(20, paciente.id, ayer)
        pendientes.guardar(vencido)
        val lista = lista()
        lista.estado.test {
            lista.marcarRealizado(vencido.id)
            val grupos = expectMostRecentItem()!!.grupos
            assertEquals(0 to 1, grupos.vencidos.size to grupos.realizados.size)
            assertNull(lista.error.value)
        }
    }

    @Test
    fun `un lector no puede marcarlo`() = probarPendientes {
        val vencido = pendienteFicticio(20, paciente.id, ayer)
        pendientes.guardar(vencido)
        cambiarRol(Rol.LECTOR)
        val lista = lista()
        lista.estado.test {
            assertFalse(expectMostRecentItem()!!.puedeEditar)
            lista.marcarRealizado(vencido.id)
            assertEquals(R.string.error_sin_permiso, lista.error.value)
            assertEquals(listOf(vencido), pendientes.todos)
        }
    }

    @Test
    fun `al cambiar de paciente se quitan los filtros`() = probarPendientes {
        pendientes.guardar(pendienteFicticio(24, otroPaciente.id, manana))
        val lista = lista()
        lista.estado.test {
            lista.filtrar(FiltroPendientes(tipos = setOf(TipoPendiente.EXAMEN)))
            elegir(otroPaciente)
            assertEquals(FiltroPendientes(), lista.filtro.value)
            assertEquals(listOf("Pendiente 24"), expectMostRecentItem()!!.grupos.proximos.titulos())
            elegir(null)
            assertFalse(expectMostRecentItem()!!.hayPaciente)
        }
    }

    @Test
    fun `un colaborador puede editar`() = probarPendientes {
        cambiarRol(Rol.COLABORADOR)
        lista().estado.test { assertTrue(expectMostRecentItem()!!.puedeEditar) }
    }
}
