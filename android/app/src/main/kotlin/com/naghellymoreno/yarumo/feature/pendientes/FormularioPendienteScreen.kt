package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.feature.pendientes.FormularioPendienteViewModel.Campos
import com.naghellymoreno.yarumo.feature.pendientes.FormularioPendienteViewModel.Cierre
import com.naghellymoreno.yarumo.feature.personas.CampoFecha
import com.naghellymoreno.yarumo.feature.recordatorios.SeccionRecordatorios
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.CampoOpciones
import com.naghellymoreno.yarumo.ui.components.Interruptor
import com.naghellymoreno.yarumo.ui.components.Opcion
import com.naghellymoreno.yarumo.ui.components.TituloPantalla
import java.time.LocalTime

@Composable
fun FormularioPendienteScreen(
    onGuardado: (sinRecordatorios: Boolean) -> Unit,
    onCancelar: () -> Unit,
    viewModel: FormularioPendienteViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.cierre) {
        estado.cierre?.let { onGuardado(it == Cierre.GUARDADO_SIN_RECORDATORIOS) }
    }
    FormularioPendienteContenido(estado, viewModel::cambiar, viewModel::guardar, onCancelar)
}

@Composable
internal fun FormularioPendienteContenido(
    estado: FormularioPendienteViewModel.Estado,
    onCambio: (Campos) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TituloPantalla(
                stringResource(if (estado.editando) R.string.pendiente_editar else R.string.pendiente_nuevo),
                Modifier.padding(horizontal = 24.dp),
            )
            if (estado.cargado) {
                Text(
                    text = stringResource(R.string.pendiente_para, estado.paciente),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Datos(estado, onCambio)
            }
        }
        // Fuera del desplazamiento: guardar siempre queda a un toque.
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
            estado.error?.let {
                Text(
                    text = stringResource(it.texto),
                    modifier = Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            BotonYarumo(
                stringResource(R.string.accion_guardar), onGuardar, Modifier.fillMaxWidth(), estado.puedeGuardar,
            )
            BotonDiscreto(stringResource(R.string.accion_cancelar), onCancelar, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Datos(estado: FormularioPendienteViewModel.Estado, onCambio: (Campos) -> Unit) {
    val campos = estado.campos
    CampoTexto(
        R.string.documento_titulo, campos.titulo, error = estado.error?.campo == Campo.TITULO,
    ) { onCambio(campos.copy(titulo = it)) }
    CampoOpciones(
        titulo = R.string.documento_tipo,
        elegida = stringResource(campos.tipo.texto),
        opciones = TipoPendiente.entries,
        nombre = { stringResource(it.texto) },
        onElegir = { onCambio(campos.copy(tipo = it)) },
    )
    CampoOpciones(
        titulo = R.string.documento_especialidad,
        elegida = estado.especialidades.find { it.id == campos.especialidadId }?.nombre.orEmpty(),
        opciones = estado.especialidades,
        nombre = { it.nombre },
        onElegir = { onCambio(campos.copy(especialidadId = it.id)) },
    )
    CampoFecha(
        titulo = R.string.pendiente_fecha,
        fecha = campos.fecha,
        onCambio = { onCambio(campos.copy(fecha = it)) },
        futura = true,
        abiertoAlInicio = estado.reprogramando,
    )
    if (campos.fecha != null) CampoHora(campos.hora) { onCambio(campos.copy(hora = it)) }
    CampoTexto(R.string.pendiente_lugar, campos.lugar) { onCambio(campos.copy(lugar = it)) }
    CampoTexto(R.string.formulario_notas, campos.notas, variasLineas = true) { onCambio(campos.copy(notas = it)) }
    if (estado.editando) {
        CampoOpciones(
            titulo = R.string.documento_estado,
            elegida = stringResource(campos.estado.texto),
            opciones = EstadoPendiente.entries,
            nombre = { stringResource(it.texto) },
            onElegir = { onCambio(campos.copy(estado = it)) },
        )
    } else {
        SeccionRecordatorios(
            conFecha = campos.fecha != null,
            todoElDia = campos.hora == null,
            activas = campos.recordatorios,
            elegibles = estado.elegibles,
            onCambio = { onCambio(campos.copy(recordatorios = it)) },
        )
    }
}

@Composable
private fun CampoTexto(
    @StringRes titulo: Int,
    valor: String,
    error: Boolean = false,
    variasLineas: Boolean = false,
    onCambio: (String) -> Unit,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
        label = { Text(stringResource(titulo)) },
        isError = error,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        singleLine = !variasLineas,
    )
}

/** Hora opcional: sin ella, el pendiente es de todo el día. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoHora(hora: LocalTime?, onCambio: (LocalTime?) -> Unit) {
    var eligiendo by rememberSaveable { mutableStateOf(false) }
    Interruptor(
        titulo = R.string.pendiente_todo_el_dia,
        detalle = null,
        activo = hora == null,
        habilitado = true,
        onCambio = { if (it) onCambio(null) else eligiendo = true },
    )
    if (hora != null) {
        Opcion(
            titulo = R.string.pendiente_hora,
            detalle = null,
            modifier = Modifier.heightIn(min = 48.dp).clickable(role = Role.Button) { eligiendo = true },
        ) { Text(hora.enTexto(), style = MaterialTheme.typography.bodyLarge) }
    }
    if (eligiendo) {
        val seleccion = rememberTimePickerState(hora?.hour ?: HORA_INICIAL, hora?.minute ?: 0)
        AlertDialog(
            onDismissRequest = { eligiendo = false },
            title = { Text(stringResource(R.string.pendiente_hora)) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(seleccion) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        eligiendo = false
                        onCambio(LocalTime.of(seleccion.hour, seleccion.minute))
                    },
                ) { Text(stringResource(R.string.accion_aceptar)) }
            },
            dismissButton = {
                TextButton(onClick = { eligiendo = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
}

private const val HORA_INICIAL = 8
