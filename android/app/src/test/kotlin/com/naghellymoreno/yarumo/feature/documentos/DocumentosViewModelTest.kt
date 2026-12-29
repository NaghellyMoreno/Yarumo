package com.naghellymoreno.yarumo.feature.documentos

import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DocumentosViewModelTest {

    @Test
    fun `muestra los documentos del paciente elegido y sigue los cambios`() = probarDocumentos {
        documentos.agregar(documentoFicticio(10, paciente.id, privado = true))
        documentos.agregar(documentoFicticio(11, otroPaciente.id))
        lista().documentos.test {
            val documento = expectMostRecentItem()!!.single()
            assertEquals("Documento 10", documento.titulo)
            assertEquals("Laboratorio", documento.tipo)
            assertEquals(EstadoProceso.GUARDADO_LOCAL, documento.estado)

            elegir(otroPaciente)
            assertEquals(listOf("Documento 11"), expectMostRecentItem()!!.map { it.titulo })
        }
    }

    @Test
    fun `sin documentos la lista está vacía`() = probarDocumentos {
        lista().documentos.test { assertEquals(emptyList<Any>(), expectMostRecentItem()) }
    }
}
