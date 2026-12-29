package com.naghellymoreno.yarumo.feature.personas

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.MarcarComoPaciente
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSesionEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioFiliacionesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.ui.theme.YarumoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** El formulario real con su ViewModel, sobre repositorios en memoria. No toca la base de la app. */
class FormularioPersonaTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val personas = RepositorioPersonasEnMemoria()
    private var guardada: PersonaId? = null

    private fun texto(@StringRes id: Int) = contexto.getString(id)

    private fun mostrar() {
        runBlocking { personas.guardarGrupo(GRUPO) }
        val ids = GeneradorIdSecuencial()
        val viewModel = FormularioPersonaViewModel(
            SavedStateHandle(),
            AlmacenSesionEnMemoria(SesionLocal(ADMINISTRADOR.usuarioId, GRUPO.id)),
            personas,
            CrearPersona(personas, ids, RelojFijo()),
            EditarPersona(personas, RepositorioFiliacionesEnMemoria(personas), RelojFijo()),
            MarcarComoPaciente(personas, ids),
        )
        compose.setContent {
            YarumoTheme {
                FormularioPersonaScreen(onGuardada = { guardada = it }, onCancelar = {}, viewModel = viewModel)
            }
        }
    }

    private fun tocar(@StringRes id: Int) = compose.onNodeWithText(texto(id)).performScrollTo().performClick()

    @Test
    fun explicaElErrorYLuegoGuardaUnPaciente() {
        mostrar()
        tocar(R.string.accion_guardar)
        // En el campo y junto al botón.
        compose.onAllNodesWithText(texto(R.string.error_nombres_obligatorios), useUnmergedTree = true)
            .assertCountEquals(2)
        assertTrue(personas.todas.isEmpty())

        compose.onNode(hasSetTextAction() and hasText(texto(R.string.formulario_nombres)))
            .performScrollTo()
            .performTextInput("Ana")
        compose.onAllNodesWithText(texto(R.string.error_nombres_obligatorios), useUnmergedTree = true)
            .assertCountEquals(0)
        tocar(R.string.sexo_femenino)
        tocar(R.string.formulario_es_paciente)
        tocar(R.string.accion_guardar)

        compose.waitUntil { guardada != null }
        val creada = personas.todas.single()
        assertEquals(guardada, creada.id)
        assertEquals("Ana", creada.nombres)
        assertEquals(Sexo.FEMENINO, creada.sexo)
        assertTrue(creada.esPaciente)
    }

    @Test
    fun pideLaFechaDeFallecimientoSoloSiFallecio() {
        mostrar()
        compose.onAllNodesWithText(texto(R.string.formulario_fallecimiento)).assertCountEquals(0)
        tocar(R.string.formulario_fallecido)
        compose.onNodeWithText(texto(R.string.formulario_fallecimiento)).performScrollTo().assertIsDisplayed()
    }
}
