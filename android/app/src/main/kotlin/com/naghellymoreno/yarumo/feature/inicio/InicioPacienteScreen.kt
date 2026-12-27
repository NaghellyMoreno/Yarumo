package com.naghellymoreno.yarumo.feature.inicio

import androidx.compose.runtime.Composable
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.PantallaVacia

@Composable
fun InicioPacienteScreen() {
    PantallaVacia(titulo = R.string.inicio_paciente_titulo, texto = R.string.inicio_paciente_texto)
}
