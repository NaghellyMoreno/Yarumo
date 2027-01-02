package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** También cubre ListarPartesCuerpo: aplica la misma regla. */
class BuscarDocumentosTest {
    private val documentos = RepositorioDocumentosEnMemoria()
    private val paciente = personaFicticia(1, esPaciente = true)

    private suspend fun agregar(numero: Long, privado: Boolean, parte: String) {
        val documento = documentoFicticio(numero, paciente.id, privado)
        documentos.agregar(documento.copy(metadatos = documento.metadatos.copy(parteCuerpo = parte)))
    }

    @Test
    fun `solo el administrador encuentra los privados y sus partes del cuerpo`() = runTest {
        agregar(1, privado = false, parte = "Tórax")
        agregar(2, privado = true, parte = "Cabeza")
        val buscar = BuscarDocumentos(documentos)
        val partes = ListarPartesCuerpo(documentos)

        suspend fun titulos(actor: Actor) =
            buscar(actor, paciente.id, FiltroDocumentos(texto = "documento")).first().map { it.titulo }

        assertEquals(listOf("Documento 1", "Documento 2"), titulos(ADMINISTRADOR))
        assertEquals(listOf("Cabeza", "Tórax"), partes(ADMINISTRADOR, paciente.id).first())
        listOf(COLABORADOR, LECTOR).forEach { actor ->
            assertEquals(listOf("Documento 1"), titulos(actor))
            assertEquals(listOf("Tórax"), partes(actor, paciente.id).first())
        }
    }
}
