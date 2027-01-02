package com.naghellymoreno.yarumo.feature.especialidades

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.antecedenteFicticio
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.especialidades.DetalleEspecialidadViewModel.Estado
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class DetalleEspecialidadViewModelTest {

    @Test
    fun `muestra solo lo de esa especialidad`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        documentos.agregar(documentoFicticio(11, paciente.id, especialidadId = NEUROLOGIA))
        documentos.agregar(documentoFicticio(12, otroPaciente.id))
        pendientes.guardar(pendienteFicticio(20, paciente.id))
        pendientes.guardar(pendienteFicticio(21, paciente.id, especialidadId = NEUROLOGIA))
        pendientes.guardar(pendienteFicticio(22, paciente.id, estado = EstadoPendiente.REALIZADO))
        pendientes.guardar(pendienteFicticio(23, otroPaciente.id))
        antecedentes.guardar(antecedenteFicticio(30, otroPaciente.id))
        antecedentes.guardar(antecedenteFicticio(31, otroPaciente.id, especialidadId = NEUROLOGIA))
        detalle().estado.test {
            val detalle = expectMostRecentItem() as Estado.Detalle
            assertEquals("Cardiología", detalle.nombre)
            assertEquals(listOf("Documento 10"), detalle.documentos.map { it.titulo })
            assertEquals("Laboratorio", detalle.documentos.single().tipo)
            assertEquals(listOf("Pendiente 20"), detalle.pendientes.map { it.titulo })
            // Los antecedentes son de toda la familia, y dicen de quién.
            assertEquals(
                listOf("Condición 30" to "Persona 2 Ficticia"),
                detalle.antecedentes.map { it.condicion to it.persona },
            )
        }
    }

    @Test
    fun `al cambiar de paciente cambian los documentos y los pendientes`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        pendientes.guardar(pendienteFicticio(20, otroPaciente.id))
        detalle().estado.test {
            elegir(otroPaciente)
            val detalle = expectMostRecentItem() as Estado.Detalle
            assertEquals(0, detalle.documentos.size)
            assertEquals(listOf("Pendiente 20"), detalle.pendientes.map { it.titulo })
        }
    }

    @Test
    fun `los privados solo los ve el administrador`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id, privado = true))
        antecedentes.guardar(antecedenteFicticio(30, paciente.id, privado = true))
        detalle().estado.test {
            val completo = expectMostRecentItem() as Estado.Detalle
            assertEquals(1 to 1, completo.documentos.size to completo.antecedentes.size)
            listOf(Rol.COLABORADOR, Rol.LECTOR).forEach { rol ->
                cambiarRol(rol)
                val limitado = expectMostRecentItem() as Estado.Detalle
                assertEquals(0 to 0, limitado.documentos.size to limitado.antecedentes.size, rol.name)
                // Entre colaborador y lector el estado no cambia, y un StateFlow no lo repite.
                cambiarRol(Rol.ADMINISTRADOR)
                expectMostRecentItem()
            }
        }
    }

    @Test
    fun `sin datos cada pestaña queda vacía`() = probarEspecialidades {
        detalle().estado.test {
            assertEquals(
                Estado.Detalle("Cardiología", true, emptyList(), emptyList(), emptyList()),
                expectMostRecentItem(),
            )
            elegir(null)
            assertFalse((expectMostRecentItem() as Estado.Detalle).hayPaciente)
        }
    }

    @Test
    fun `avisa si la especialidad no existe`() = probarEspecialidades {
        detalle(EspecialidadId(uuidFicticio(99))).estado.test {
            assertEquals(Estado.NoExiste, expectMostRecentItem())
        }
    }
}
