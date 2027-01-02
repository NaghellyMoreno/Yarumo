package com.naghellymoreno.yarumo.feature.archivos

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.naghellymoreno.yarumo.domain.falsos.LABORATORIO
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.feature.documentos.DocumentoResumen
import com.naghellymoreno.yarumo.feature.documentos.EntornoDocumentos
import com.naghellymoreno.yarumo.feature.documentos.probarDocumentos
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GaleriaViewModelTest {
    private val radiografia = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == "Radiografía" }.id

    /** 10: laboratorio de cardiología. 11: radiografía de tórax en neurología. 12: privado. 13: de otro paciente. */
    private suspend fun EntornoDocumentos.llenar() {
        documentos.agregar(documentoFicticio(10, paciente.id))
        val once = documentoFicticio(11, paciente.id, especialidadId = NEUROLOGIA)
        documentos.agregar(
            once.copy(
                metadatos = once.metadatos.copy(
                    tipoId = radiografia, parteCuerpo = "Tórax", fechaDocumento = LocalDate.parse("2026-05-01"),
                ),
            ),
        )
        documentos.agregar(documentoFicticio(12, paciente.id, privado = true))
        documentos.agregar(documentoFicticio(13, otroPaciente.id))
    }

    /** Espera a que los resultados sean los [numeros]; si nunca lo son, Turbine falla por tiempo. */
    private suspend fun ReceiveTurbine<List<DocumentoResumen>?>.esperar(vararg numeros: Int) {
        val titulos = numeros.map { "Documento $it" }
        while (awaitItem()?.map { it.titulo } != titulos) Unit
    }

    @Test
    fun `muestra los del paciente elegido y respeta el rol`() = probarDocumentos {
        llenar()
        galeria().resultados.test {
            esperar(10, 11, 12)
            cambiarRol(Rol.LECTOR)
            esperar(10, 11)
        }
    }

    @Test
    fun `combina filtros y los quita`() = probarDocumentos {
        llenar()
        val viewModel = galeria()
        viewModel.resultados.test {
            esperar(10, 11, 12)
            viewModel.filtrar(FiltroDocumentos(tipos = setOf(LABORATORIO)))
            esperar(10, 12)
            viewModel.filtrar(FiltroDocumentos(tipos = setOf(LABORATORIO), especialidades = setOf(NEUROLOGIA)))
            esperar()
            viewModel.filtrar(FiltroDocumentos(especialidades = setOf(NEUROLOGIA), partesCuerpo = setOf("TORAX")))
            esperar(11)
            viewModel.quitarFiltros()
            esperar(10, 11, 12)
            viewModel.filtrar(FiltroDocumentos(soloImagenDiagnostica = true))
            esperar(11)
        }
    }

    @Test
    fun `el texto cambia de inmediato, pero solo busca al dejar de escribir`() = probarDocumentos {
        llenar()
        val viewModel = galeria()
        viewModel.resultados.test {
            esperar(10, 11, 12)
            listOf("t", "to", "radio").forEach {
                viewModel.filtrar(viewModel.filtro.value.copy(texto = it))
                assertEquals(it, viewModel.filtro.value.texto)
            }
            expectNoEvents()
            // El siguiente resultado ya es el del texto completo: no hubo búsquedas intermedias.
            assertEquals(listOf("Documento 11"), awaitItem()?.map { it.titulo })
        }
    }

    @Test
    fun `al cambiar de paciente quita los filtros`() = probarDocumentos {
        llenar()
        val viewModel = galeria()
        viewModel.resultados.test {
            viewModel.filtrar(FiltroDocumentos(partesCuerpo = setOf("Tórax")))
            esperar(11)
            elegir(otroPaciente)
            esperar(13)
            assertEquals(FiltroDocumentos(), viewModel.filtro.value)
        }
    }

    @Test
    fun `ofrece tipos, especialidades y las partes ya usadas`() = probarDocumentos {
        llenar()
        galeria().opciones.test {
            val opciones = expectMostRecentItem()
            assertEquals(TIPOS_DOCUMENTO_INICIALES, opciones.tipos)
            assertEquals(9, opciones.especialidades.size)
            assertEquals(listOf("Tórax"), opciones.partesCuerpo)
        }
    }

    @Test
    fun `sin documentos la galería está vacía`() = probarDocumentos {
        galeria().resultados.test { esperar() }
    }
}
