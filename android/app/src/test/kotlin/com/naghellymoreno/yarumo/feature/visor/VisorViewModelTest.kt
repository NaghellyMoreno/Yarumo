package com.naghellymoreno.yarumo.feature.visor

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.documentos.probarDocumentos
import com.naghellymoreno.yarumo.feature.visor.VisorViewModel.Estado
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VisorViewModelTest {
    @Test
    fun `entrega el original y lo retira a quien no puede ver un privado`() = probarDocumentos {
        documentos.agregar(documentoFicticio(50, paciente.id, privado = true))
        archivos.confirmar(id)
        visor().estado.test {
            assertEquals(
                Estado.Listo("Documento 50", FormatoArchivo.PDF, "/ficticio/${id.valor}"), expectMostRecentItem(),
            )
            cambiarRol(Rol.LECTOR)
            assertEquals(Estado.NoExiste, expectMostRecentItem())
        }
    }

    @Test
    fun `avisa si el documento no existe o su archivo no está`() = probarDocumentos {
        visor().estado.test {
            assertEquals(Estado.NoExiste, expectMostRecentItem())
            documentos.agregar(documentoFicticio(50, paciente.id))
            assertEquals(Estado.SinArchivo, expectMostRecentItem())
        }
    }
}
