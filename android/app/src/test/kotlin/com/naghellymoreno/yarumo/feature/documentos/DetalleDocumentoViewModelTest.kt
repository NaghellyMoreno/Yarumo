package com.naghellymoreno.yarumo.feature.documentos

import app.cash.turbine.test
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarEspecialidad
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.documentos.DetalleDocumentoViewModel.Estado
import com.naghellymoreno.yarumo.feature.especialidades.probarEspecialidades
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DetalleDocumentoViewModelTest {

    @Test
    fun `cambia la especialidad y conserva los demás datos`() = probarEspecialidades {
        val original = documentoFicticio(10, paciente.id)
        documentos.agregar(original)
        val viewModel = documento(original.id)
        viewModel.estado.test {
            val antes = expectMostRecentItem() as Estado.Detalle
            assertEquals("Cardiología", antes.especialidad)
            assertFalse(antes.opciones.any { it.id == CARDIOLOGIA })

            viewModel.cambiarEspecialidad(NEUROLOGIA)
            assertEquals("Neurología", (expectMostRecentItem() as Estado.Detalle).especialidad)
            assertEquals(
                original.copy(metadatos = original.metadatos.copy(especialidadId = NEUROLOGIA)),
                documentos.todos.single(),
            )
        }
    }

    @Test
    fun `no propone las especialidades ocultas`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        ActivarEspecialidad(especialidades)(ADMINISTRADOR, GRUPO.id, NEUROLOGIA, activa = false)
        documento(DocumentoId(uuidFicticio(10))).estado.test {
            assertFalse((expectMostRecentItem() as Estado.Detalle).opciones.any { it.id == NEUROLOGIA })
        }
    }

    @Test
    fun `el lector lo ve, pero no puede cambiarlo`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id))
        cambiarRol(Rol.LECTOR)
        val viewModel = documento(DocumentoId(uuidFicticio(10)))
        viewModel.estado.test {
            assertTrue((expectMostRecentItem() as Estado.Detalle).opciones.isEmpty())

            viewModel.cambiarEspecialidad(NEUROLOGIA)
            assertEquals(R.string.error_sin_permiso, (expectMostRecentItem() as Estado.Detalle).error)
            assertEquals(CARDIOLOGIA, documentos.todos.single().metadatos.especialidadId)
        }
    }

    @Test
    fun `un documento privado no existe para quien no es administrador`() = probarEspecialidades {
        documentos.agregar(documentoFicticio(10, paciente.id, privado = true))
        documento(DocumentoId(uuidFicticio(10))).estado.test {
            assertTrue(expectMostRecentItem() is Estado.Detalle)
            cambiarRol(Rol.COLABORADOR)
            assertEquals(Estado.NoExiste, expectMostRecentItem())
        }
    }
}
