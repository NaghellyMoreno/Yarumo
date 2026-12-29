package com.naghellymoreno.yarumo.feature.personas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.Interruptor
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun FormularioPersonaScreen(
    onGuardada: (PersonaId) -> Unit,
    onCancelar: () -> Unit,
    viewModel: FormularioPersonaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.guardada) {
        estado.guardada?.let(onGuardada)
    }
    FormularioPersonaContenido(estado, viewModel::cambiar, viewModel::guardar, onCancelar)
}

@Composable
internal fun FormularioPersonaContenido(
    estado: FormularioPersonaViewModel.Estado,
    onCambio: (FormularioPersonaViewModel.Campos) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
) {
    val campos = estado.campos
    val margen = Modifier.padding(horizontal = 24.dp)
    fun errorDe(campo: Campo) = estado.error?.takeIf { it.campo == campo }?.texto

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TituloPantalla(
            stringResource(if (estado.editando) R.string.formulario_editar else R.string.formulario_nueva),
            margen,
        )
        if (!estado.cargando) {
            val errorNombres = errorDe(Campo.NOMBRES)
            OutlinedTextField(
                value = campos.nombres,
                onValueChange = { onCambio(campos.copy(nombres = it)) },
                modifier = margen.fillMaxWidth(),
                label = { Text(stringResource(R.string.formulario_nombres)) },
                isError = errorNombres != null,
                supportingText = errorNombres?.let { { Text(stringResource(it)) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
            )
            OutlinedTextField(
                value = campos.apellidos,
                onValueChange = { onCambio(campos.copy(apellidos = it)) },
                modifier = margen.fillMaxWidth(),
                label = { Text(stringResource(R.string.formulario_apellidos)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
            )
            ElegirSexo(campos.sexo, onElegir = { onCambio(campos.copy(sexo = it)) })
            CampoFecha(
                titulo = R.string.formulario_nacimiento,
                fecha = campos.fechaNacimiento,
                onCambio = { onCambio(campos.copy(fechaNacimiento = it)) },
                error = errorDe(Campo.FECHA_NACIMIENTO),
            )
            Interruptor(
                titulo = R.string.formulario_fallecido,
                detalle = null,
                activo = campos.fallecido,
                habilitado = true,
                // Sin la marca, la fecha no se vería y el dominio la rechazaría.
                onCambio = {
                    onCambio(campos.copy(fallecido = it, fechaFallecimiento = campos.fechaFallecimiento.takeIf { _ -> it }))
                },
            )
            if (campos.fallecido) {
                CampoFecha(
                    titulo = R.string.formulario_fallecimiento,
                    fecha = campos.fechaFallecimiento,
                    onCambio = { onCambio(campos.copy(fechaFallecimiento = it)) },
                    error = errorDe(Campo.FECHA_FALLECIMIENTO),
                )
            }
            Interruptor(
                titulo = R.string.formulario_es_paciente,
                detalle = if (estado.yaEraPaciente) {
                    R.string.formulario_ya_es_paciente
                } else {
                    R.string.formulario_es_paciente_detalle
                },
                activo = campos.esPaciente,
                habilitado = !estado.yaEraPaciente,
                onCambio = { onCambio(campos.copy(esPaciente = it)) },
            )
            OutlinedTextField(
                value = campos.notas,
                onValueChange = { onCambio(campos.copy(notas = it)) },
                modifier = margen.fillMaxWidth(),
                label = { Text(stringResource(R.string.formulario_notas)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 3,
            )
        }
        // Se repite junto al botón: el campo con el error puede haber quedado fuera de la pantalla.
        estado.error?.let {
            Text(
                text = stringResource(it.texto),
                modifier = margen.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        BotonYarumo(
            texto = stringResource(R.string.accion_guardar),
            onClick = onGuardar,
            modifier = margen.fillMaxWidth(),
            habilitado = !estado.ocupado && !estado.cargando,
        )
        BotonDiscreto(stringResource(R.string.accion_cancelar), onCancelar, margen.fillMaxWidth())
    }
}

@Composable
private fun ElegirSexo(elegido: Sexo, onElegir: (Sexo) -> Unit) {
    Text(
        text = stringResource(R.string.formulario_sexo),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp),
        style = MaterialTheme.typography.bodyLarge,
    )
    Column(Modifier.selectableGroup()) {
        listOf(Sexo.FEMENINO, Sexo.MASCULINO, Sexo.NO_ESPECIFICADO).forEach { sexo ->
            FilaRadio(stringResource(sexo.texto), sexo == elegido) { onElegir(sexo) }
        }
    }
}

/** Toda la fila es el control, con al menos 48 dp de alto. */
@Composable
internal fun FilaRadio(texto: String, elegida: Boolean, onElegir: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(elegida, role = Role.RadioButton, onClick = onElegir)
            .heightIn(min = 48.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = elegida, onClick = null)
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}
