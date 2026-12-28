package com.naghellymoreno.yarumo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** RNF-09: los textos deben tener un contraste de 4,5:1 (AA) en los dos temas. */
class ContrasteTest {

    private fun contraste(a: Color, b: Color): Float {
        val (claro, oscuro) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (claro + 0.05f) / (oscuro + 0.05f)
    }

    private fun parejas(e: ColorScheme) = mapOf(
        "primary" to (e.onPrimary to e.primary),
        "primaryContainer" to (e.onPrimaryContainer to e.primaryContainer),
        "secondary" to (e.onSecondary to e.secondary),
        "secondaryContainer" to (e.onSecondaryContainer to e.secondaryContainer),
        "tertiary" to (e.onTertiary to e.tertiary),
        "tertiaryContainer" to (e.onTertiaryContainer to e.tertiaryContainer),
        "error" to (e.onError to e.error),
        "errorContainer" to (e.onErrorContainer to e.errorContainer),
        "texto sobre fondo" to (e.onSurface to e.surface),
        "texto secundario sobre fondo" to (e.onSurfaceVariant to e.surface),
        "texto secundario sobre barras" to (e.onSurfaceVariant to e.surfaceContainer),
        "texto secundario sobre diálogos" to (e.onSurfaceVariant to e.surfaceContainerHigh),
        "títulos sobre fondo" to (e.primary to e.surface),
        "título de la barra" to (e.primary to e.surfaceContainer),
        "botones de diálogo" to (e.primary to e.surfaceContainerHigh),
        "etiqueta activa de la barra inferior" to (e.secondary to e.surfaceContainer),
        "errores sobre fondo" to (e.error to e.surface),
        "inverso" to (e.inverseOnSurface to e.inverseSurface),
    )

    private fun incumplen(esquema: ColorScheme) =
        parejas(esquema).mapValues { (_, colores) -> contraste(colores.first, colores.second) }.filterValues { it < 4.5f }

    @Test
    fun `el tema claro cumple AA`() = assertEquals(emptyMap<String, Float>(), incumplen(EsquemaClaro))

    @Test
    fun `el tema oscuro cumple AA`() = assertEquals(emptyMap<String, Float>(), incumplen(EsquemaOscuro))
}
