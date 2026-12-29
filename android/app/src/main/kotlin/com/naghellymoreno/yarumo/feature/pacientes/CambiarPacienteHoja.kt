package com.naghellymoreno.yarumo.feature.pacientes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.feature.personas.FilaPersona
import com.naghellymoreno.yarumo.feature.personas.descripcion
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto

/** Cambio rápido desde el encabezado del inicio. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CambiarPacienteHoja(
    estado: PacientesViewModel.Estado,
    onElegir: (PersonaId) -> Unit,
    onVerTodos: () -> Unit,
    onCerrar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onCerrar) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    text = stringResource(R.string.pacientes_cambiar_titulo),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (estado.errorAlElegir) ErrorAlElegir(Modifier.padding(horizontal = 24.dp))
            }
            items(estado.pacientes, key = { it.id.valor.toString() }) { paciente ->
                val detalle = if (paciente.id == estado.elegidoId) {
                    stringResource(
                        R.string.persona_datos_unidos,
                        paciente.descripcion(),
                        stringResource(R.string.pacientes_elegido),
                    )
                } else {
                    paciente.descripcion()
                }
                FilaPersona(paciente, detalle, onClick = { onElegir(paciente.id) })
            }
            item {
                BotonDiscreto(
                    stringResource(R.string.pacientes_ver_todos),
                    onVerTodos,
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
            }
        }
    }
}
