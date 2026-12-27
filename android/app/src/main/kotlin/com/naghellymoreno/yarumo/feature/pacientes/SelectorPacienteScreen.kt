package com.naghellymoreno.yarumo.feature.pacientes

import androidx.compose.runtime.Composable
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.PantallaVacia

@Composable
fun SelectorPacienteScreen() {
    PantallaVacia(titulo = R.string.selector_paciente_titulo, texto = R.string.selector_paciente_texto)
}
