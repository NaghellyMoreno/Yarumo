package com.naghellymoreno.yarumo.feature.documentos

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.DescartarBorrador
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarPartesCuerpo
import com.naghellymoreno.yarumo.domain.casosdeuso.PrepararArchivo
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AlmacenArchivosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSesionEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.ui.theme.YarumoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** El formulario real con su ViewModel, todo en memoria. No toca la base ni los archivos de la app. */
class FormularioDocumentoTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val paciente = personaFicticia(1, esPaciente = true)
    private val personas = RepositorioPersonasEnMemoria()
    private val documentos = RepositorioDocumentosEnMemoria()
    private val archivos = AlmacenArchivosEnMemoria()
    private var guardado: Boolean? = null

    private fun texto(@StringRes id: Int, vararg datos: Any) = contexto.getString(id, *datos)

    private fun mostrar() {
        runBlocking {
            personas.guardarGrupo(GRUPO)
            personas.guardar(paciente)
        }
        val especialidades = RepositorioEspecialidadesEnMemoria()
        val viewModel = FormularioDocumentoViewModel(
            SavedStateHandle(mapOf("documentoId" to uuidFicticio(50).toString(), "origen" to "content://ficticio/1")),
            AlmacenSesionEnMemoria(SesionLocal(ADMINISTRADOR.usuarioId, GRUPO.id, paciente.id)),
            personas,
            documentos,
            especialidades,
            archivos,
            PrepararArchivo(archivos),
            AgregarDocumento(documentos, personas, especialidades, archivos, RelojFijo()),
            DescartarBorrador(documentos, archivos),
            ListarPartesCuerpo(documentos),
            RelojFijo(),
        )
        compose.setContent {
            YarumoTheme { FormularioDocumentoScreen(onCerrar = { guardado = it }, viewModel = viewModel) }
        }
    }

    @Test
    fun guardaConUnSoloToqueSinDesplazarLaPantalla() {
        mostrar()
        compose.onNodeWithText(texto(R.string.accion_guardar)).assertIsDisplayed().assertIsEnabled().performClick()
        compose.waitUntil { guardado != null }
        assertEquals(true, guardado)
        val documento = documentos.todos.single()
        assertEquals(paciente.id, documento.pacienteId)
        assertEquals(texto(R.string.documento_titulo_con_fecha, "15 de junio de 2026"), documento.metadatos.titulo)
    }

    @Test
    fun cambiaElTipoYLoMarcaPrivado() {
        mostrar()
        compose.onNodeWithText(texto(R.string.documento_tipo)).performScrollTo().performClick()
        compose.onNodeWithText("Laboratorio").performClick()
        compose.onNodeWithText(texto(R.string.documento_privado)).performScrollTo().performClick()
        compose.onNodeWithText(texto(R.string.accion_guardar)).performClick()
        compose.waitUntil { guardado != null }
        assertTrue(documentos.todos.single().metadatos.privado)
    }

    @Test
    fun preguntaAntesDeDescartar() {
        mostrar()
        compose.onNodeWithText(texto(R.string.accion_cancelar)).performClick()
        compose.onNodeWithText(texto(R.string.documento_seguir)).performClick()
        assertEquals(1, archivos.borradores.size)
        compose.onNodeWithText(texto(R.string.accion_cancelar)).performClick()
        compose.onNodeWithText(texto(R.string.documento_descartar)).performClick()
        compose.waitUntil { guardado != null }
        assertEquals(false, guardado)
        assertTrue(archivos.borradores.isEmpty())
    }
}
