package com.naghellymoreno.yarumo.feature.personas

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun textoEdad(edad: Int?): String = when (edad) {
    null -> stringResource(R.string.persona_edad_desconocida)
    0 -> stringResource(R.string.persona_edad_menos_de_uno)
    else -> pluralStringResource(R.plurals.persona_edad, edad, edad)
}

/** Edad y, si aplica, que falleció. */
@Composable
internal fun PersonaResumen.descripcion(): String {
    val edad = textoEdad(edad)
    return if (fallecido) {
        stringResource(R.string.persona_datos_unidos, edad, stringResource(R.string.persona_fallecido))
    } else {
        edad
    }
}

internal fun LocalDate.enTexto(): String =
    format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.forLanguageTag("es-CO")))

@get:StringRes
internal val Sexo.texto: Int
    get() = when (this) {
        Sexo.FEMENINO -> R.string.sexo_femenino
        Sexo.MASCULINO -> R.string.sexo_masculino
        Sexo.NO_ESPECIFICADO -> R.string.sexo_no_especificado
    }
