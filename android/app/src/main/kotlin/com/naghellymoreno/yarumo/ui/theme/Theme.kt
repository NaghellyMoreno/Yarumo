package com.naghellymoreno.yarumo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Tema de la app. No usa colores dinámicos, para verse igual en todos los celulares. */
@Composable
fun YarumoTheme(
    temaOscuro: Boolean = isSystemInDarkTheme(),
    contenido: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (temaOscuro) EsquemaOscuro else EsquemaClaro,
        typography = TipografiaYarumo,
        content = contenido,
    )
}
