package com.naghellymoreno.yarumo.feature.especialidades

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarEspecialidad
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EspecialidadesViewModelTest {

    private fun EspecialidadesViewModel.Estado.conteos() =
        especialidades.filter { it.documentos + it.pendientes > 0 }
            .associate { it.nombre to (it.documentos to it.pendientes) }

    @Test
    fun `muestra las activas en su orden`() = probarEspecialidades {
        ActivarEspecialidad(especialidades)(ADMINISTRADOR, GRUPO.id, NEUROLOGIA, activa = false)
        lista().estado.test {
            assertEquals(
                ESPECIALIDADES_INICIALES.map { it.nombre } - "Neurología",
                expectMostRecentItem()!!.especialidades.map { it.nombre },
            )
        }
    }

    @Test
    fun `cuenta los documentos y los pendientes sin hacer del paciente elegido`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        documentos.agregar(documentoFicticio(11, paciente.id))
        documentos.agregar(documentoFicticio(12, otroPaciente.id, especialidadId = NEUROLOGIA))
        // Vencido: sigue pendiente.
        pendientes.guardar(pendienteFicticio(20, paciente.id, fechaHora = Instant.EPOCH))
        pendientes.guardar(pendienteFicticio(21, paciente.id, estado = EstadoPendiente.REALIZADO))
        lista().estado.test {
            assertEquals(mapOf("Cardiología" to (2 to 1)), expectMostRecentItem()!!.conteos())

            documentos.agregar(documentoFicticio(13, paciente.id))
            assertEquals(mapOf("Cardiología" to (3 to 1)), expectMostRecentItem()!!.conteos())

            elegir(otroPaciente)
            assertEquals(mapOf("Neurología" to (1 to 0)), expectMostRecentItem()!!.conteos())
        }
    }

    @Test
    fun `solo el administrador cuenta los documentos privados`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id, privado = true))
        lista().estado.test {
            assertEquals(1, expectMostRecentItem()!!.especialidades.single { it.id == CARDIOLOGIA }.documentos)
            listOf(Rol.COLABORADOR, Rol.LECTOR).forEach { rol ->
                cambiarRol(rol)
                assertEquals(0, expectMostRecentItem()!!.especialidades.sumOf { it.documentos })
                // Entre colaborador y lector el estado no cambia, y un StateFlow no lo repite.
                cambiarRol(Rol.ADMINISTRADOR)
                expectMostRecentItem()
            }
        }
    }

    @Test
    fun `solo el administrador ve la gestión del catálogo`() = probarEspecialidades {
        lista().estado.test {
            assertTrue(expectMostRecentItem()!!.puedeGestionar)
            listOf(Rol.COLABORADOR, Rol.LECTOR).forEach { rol ->
                cambiarRol(rol)
                assertFalse(expectMostRecentItem()!!.puedeGestionar, rol.name)
                // Entre colaborador y lector el estado no cambia, y un StateFlow no lo repite.
                cambiarRol(Rol.ADMINISTRADOR)
                expectMostRecentItem()
            }
        }
    }

    @Test
    fun `sin paciente elegido muestra las especialidades sin conteos`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        elegir(null)
        lista().estado.test {
            val estado = expectMostRecentItem()!!
            assertFalse(estado.hayPaciente)
            assertEquals(ESPECIALIDADES_INICIALES.size, estado.especialidades.size)
            assertEquals(emptyMap<String, Any>(), estado.conteos())
        }
    }
}
