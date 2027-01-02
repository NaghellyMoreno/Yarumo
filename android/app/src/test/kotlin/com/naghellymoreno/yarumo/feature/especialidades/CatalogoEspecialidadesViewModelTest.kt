package com.naghellymoreno.yarumo.feature.especialidades

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad.Direccion
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.especialidades.CatalogoEspecialidadesViewModel.Estado
import kotlinx.coroutines.flow.first
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CatalogoEspecialidadesViewModelTest {

    private suspend fun EntornoEspecialidades.guardadas() = especialidades.observarDelGrupo(GRUPO.id).first()

    @Test
    fun `un rol distinto de administrador no ve ni cambia el catálogo`() = probarEspecialidades {
        val viewModel = catalogo()
        viewModel.estado.test {
            listOf(Rol.COLABORADOR, Rol.LECTOR).forEach { rol ->
                cambiarRol(rol)
                assertEquals(Estado.SinPermiso, expectMostRecentItem(), rol.name)

                viewModel.activar(CARDIOLOGIA, false)
                viewModel.mover(CARDIOLOGIA, Direccion.ARRIBA)
                viewModel.editar(guardadas().first())
                viewModel.escribir("Cambiada")
                viewModel.guardarEdicion()
                assertEquals(ESPECIALIDADES_INICIALES, guardadas())

                cambiarRol(Rol.ADMINISTRADOR)
                expectMostRecentItem()
            }
        }
    }

    @Test
    fun `renombra una especialidad`() = probarEspecialidades {
        val viewModel = catalogo()
        viewModel.estado.test {
            val cardiologia = (expectMostRecentItem() as Estado.Catalogo).especialidades.single { it.id == CARDIOLOGIA }
            viewModel.editar(cardiologia)
            assertEquals("Cardiología", (expectMostRecentItem() as Estado.Catalogo).edicion?.nombre)

            viewModel.escribir("Corazón")
            viewModel.guardarEdicion()
            val estado = expectMostRecentItem() as Estado.Catalogo
            assertNull(estado.edicion)
            assertEquals("Corazón", estado.especialidades.single { it.id == CARDIOLOGIA }.nombre)
        }
    }

    @Test
    fun `crea una especialidad del grupo`() = probarEspecialidades {
        val viewModel = catalogo()
        viewModel.estado.test {
            viewModel.editar(null)
            viewModel.escribir("Odontología")
            viewModel.guardarEdicion()
            val nueva = (expectMostRecentItem() as Estado.Catalogo).especialidades.single { it.nombre == "Odontología" }
            assertEquals(GRUPO.id, nueva.grupoId)
        }
    }

    @Test
    fun `un nombre vacío o repetido deja el diálogo abierto con el error`() = probarEspecialidades {
        val viewModel = catalogo()
        viewModel.estado.test {
            viewModel.editar(null)
            viewModel.guardarEdicion()
            assertEquals(
                R.string.error_especialidad_obligatoria,
                (expectMostRecentItem() as Estado.Catalogo).edicion?.error,
            )
            viewModel.escribir("cardiología")
            viewModel.guardarEdicion()
            assertEquals(
                R.string.error_especialidad_repetida,
                (expectMostRecentItem() as Estado.Catalogo).edicion?.error,
            )
            viewModel.cancelarEdicion()
            assertNull((expectMostRecentItem() as Estado.Catalogo).edicion)
        }
    }

    @Test
    fun `cambia el orden`() = probarEspecialidades {
        val viewModel = catalogo()
        viewModel.estado.test {
            viewModel.mover(CARDIOLOGIA, Direccion.ARRIBA)
            val orden = (expectMostRecentItem() as Estado.Catalogo).especialidades.map { it.id }
            assertEquals(orden.indexOf(CARDIOLOGIA) + 1, orden.indexOf(NEUROLOGIA))
        }
    }

    @Test
    fun `oculta una especialidad, pero no la general`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        val viewModel = catalogo()
        viewModel.estado.test {
            assertEquals(mapOf(CARDIOLOGIA to 1), (expectMostRecentItem() as Estado.Catalogo).documentos)

            viewModel.activar(CARDIOLOGIA, false)
            val oculta = expectMostRecentItem() as Estado.Catalogo
            assertFalse(oculta.especialidades.single { it.id == CARDIOLOGIA }.activa)

            viewModel.activar(ESPECIALIDAD_GENERAL, false)
            assertEquals(R.string.error_especialidad_general, (expectMostRecentItem() as Estado.Catalogo).error)
        }
    }

    @Test
    fun `avisa si no se pudo guardar y permite reintentar`() = probarEspecialidades {
        val viewModel = catalogo()
        viewModel.estado.test {
            especialidades.fallarAlGuardar = true
            viewModel.activar(CARDIOLOGIA, false)
            assertEquals(R.string.error_guardar, (expectMostRecentItem() as Estado.Catalogo).error)

            especialidades.fallarAlGuardar = false
            viewModel.activar(CARDIOLOGIA, false)
            assertNull((expectMostRecentItem() as Estado.Catalogo).error)
        }
    }
}
