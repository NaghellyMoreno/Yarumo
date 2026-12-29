package com.naghellymoreno.yarumo.feature.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.feature.pacientes.CambiarPacienteHoja
import com.naghellymoreno.yarumo.feature.pacientes.PacientesViewModel
import com.naghellymoreno.yarumo.feature.pacientes.SelectorPacienteContenido
import com.naghellymoreno.yarumo.feature.personas.PersonaResumen
import com.naghellymoreno.yarumo.feature.personas.descripcion
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

/** Con un paciente elegido muestra su inicio; si no, el selector. */
@Composable
fun InicioPacienteScreen(
    onVerPacientes: () -> Unit,
    onAgregarPaciente: () -> Unit,
    viewModel: PacientesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var cambiando by rememberSaveable { mutableStateOf(false) }
    val actual = estado ?: return
    val paciente = actual.elegido
    if (paciente == null) {
        SelectorPacienteContenido(actual, onElegir = { viewModel.elegir(it) }, onAgregar = onAgregarPaciente)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EncabezadoPaciente(paciente, onCambiar = { cambiando = true })
        // El resumen, las alertas y los pendientes llegan con sus tareas.
        TarjetaYarumo {
            Text(
                text = stringResource(R.string.inicio_paciente_texto),
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }

    if (cambiando) {
        CambiarPacienteHoja(
            estado = actual,
            onElegir = { id -> viewModel.elegir(id) { cambiando = false } },
            onVerTodos = {
                cambiando = false
                onVerPacientes()
            },
            onCerrar = { cambiando = false },
        )
    }
}

@Composable
private fun EncabezadoPaciente(paciente: PersonaResumen, onCambiar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            TituloPantalla(paciente.nombre)
            Text(paciente.descripcion(), style = MaterialTheme.typography.bodyLarge)
        }
        BotonDiscreto(stringResource(R.string.pacientes_cambiar), onCambiar)
    }
}
