package com.naghellymoreno.yarumo.feature.documentos

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.claveDeTexto
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.feature.personas.CampoFecha
import com.naghellymoreno.yarumo.feature.personas.enTexto
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.Interruptor
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun FormularioDocumentoScreen(
    onCerrar: (guardado: Boolean) -> Unit,
    viewModel: FormularioDocumentoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.cierre) {
        estado.cierre?.let { onCerrar(it == FormularioDocumentoViewModel.Cierre.GUARDADO) }
    }
    FormularioDocumentoContenido(
        estado, viewModel::cambiar, viewModel::guardar, viewModel::reintentar, viewModel::descartar,
    )
}

@Composable
internal fun FormularioDocumentoContenido(
    estado: FormularioDocumentoViewModel.Estado,
    onCambio: (FormularioDocumentoViewModel.Campos) -> Unit,
    onGuardar: (titulo: String) -> Unit,
    onReintentar: () -> Unit,
    onDescartar: () -> Unit,
) {
    var preguntando by rememberSaveable { mutableStateOf(false) }
    val campos = estado.campos
    val titulo = campos.titulo
        ?: campos.fecha?.let { stringResource(R.string.documento_titulo_con_fecha, it.enTexto()) }
        ?: stringResource(R.string.documento_titulo_sin_fecha)
    // Si el archivo de otra app no se pudo traer, no hay nada que perder.
    val cancelar = { if (estado.errorArchivo != null && !estado.unicaCopia) onDescartar() else preguntando = true }
    BackHandler(onBack = cancelar)

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TituloPantalla(stringResource(R.string.agregar_titulo), Modifier.padding(horizontal = 24.dp))
            if (estado.recuperado) {
                Text(
                    text = stringResource(R.string.documento_recuperado),
                    modifier = Modifier.padding(horizontal = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            VistaArchivo(estado)
            if (estado.errorArchivo == null) Datos(estado, titulo, onCambio)
        }
        // Fuera del desplazamiento: guardar siempre queda a un toque.
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
            estado.error?.let { Error(it.texto) }
            if (estado.errorArchivo == null) {
                BotonYarumo(
                    texto = stringResource(R.string.accion_guardar),
                    onClick = { onGuardar(titulo) },
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = estado.puedeGuardar,
                )
            } else {
                BotonYarumo(
                    texto = stringResource(R.string.documento_reintentar),
                    onClick = onReintentar,
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = !estado.ocupado,
                )
            }
            BotonDiscreto(
                stringResource(R.string.accion_cancelar),
                cancelar,
                Modifier.fillMaxWidth(),
            )
        }
    }

    if (preguntando) {
        AlertDialog(
            onDismissRequest = { preguntando = false },
            title = { Text(stringResource(R.string.documento_descartar_titulo)) },
            text = { Text(stringResource(R.string.documento_descartar_texto)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        preguntando = false
                        onDescartar()
                    },
                ) { Text(stringResource(R.string.documento_descartar)) }
            },
            dismissButton = {
                TextButton(onClick = { preguntando = false }) { Text(stringResource(R.string.documento_seguir)) }
            },
        )
    }
}

@Composable
private fun VistaArchivo(estado: FormularioDocumentoViewModel.Estado) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .padding(horizontal = 24.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val archivo = estado.archivo
        when {
            estado.errorArchivo != null -> Error(estado.errorArchivo)
            archivo == null -> {
                CircularProgressIndicator(Modifier.size(32.dp))
                Text(stringResource(R.string.documento_preparando), style = MaterialTheme.typography.bodyLarge)
            }
            else -> {
                Miniatura(estado.miniatura, archivo.formato, Modifier.size(96.dp))
                Text(
                    text = stringResource(
                        R.string.persona_datos_unidos,
                        stringResource(
                            when (archivo.formato) {
                                FormatoArchivo.PDF -> R.string.documento_pdf
                                FormatoArchivo.JPEG, FormatoArchivo.PNG -> R.string.documento_foto
                            },
                        ),
                        android.text.format.Formatter.formatShortFileSize(LocalContext.current, archivo.tamanoBytes),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun Datos(
    estado: FormularioDocumentoViewModel.Estado,
    titulo: String,
    onCambio: (FormularioDocumentoViewModel.Campos) -> Unit,
) {
    val campos = estado.campos
    val opciones = estado.opciones
    fun errorDe(campo: Campo) = estado.error?.takeIf { it.campo == campo }?.texto

    CampoOpciones(
        titulo = R.string.persona_paciente,
        elegida = opciones.pacientes.find { it.id == campos.pacienteId }?.nombre
            ?: stringResource(
                if (opciones.pacientes.isEmpty()) {
                    R.string.documento_sin_pacientes
                } else {
                    R.string.documento_elegir_paciente
                },
            ),
        opciones = opciones.pacientes,
        nombre = { it.nombre },
        onElegir = { onCambio(campos.copy(pacienteId = it.id)) },
    )
    val errorTitulo = errorDe(Campo.TITULO)
    OutlinedTextField(
        value = titulo,
        onValueChange = { onCambio(campos.copy(titulo = it)) },
        modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
        label = { Text(stringResource(R.string.documento_titulo)) },
        isError = errorTitulo != null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        singleLine = true,
    )
    CampoOpciones(
        titulo = R.string.documento_tipo,
        elegida = opciones.tipos.find { it.id == campos.tipoId }?.nombre.orEmpty(),
        opciones = opciones.tipos,
        nombre = { it.nombre },
        onElegir = { onCambio(campos.copy(tipoId = it.id)) },
    )
    if (estado.pideParteCuerpo) {
        CampoParteCuerpo(campos.parteCuerpo, opciones.partesCuerpo) { onCambio(campos.copy(parteCuerpo = it)) }
    }
    CampoFecha(
        titulo = R.string.documento_fecha,
        fecha = campos.fecha,
        onCambio = { onCambio(campos.copy(fecha = it)) },
        error = errorDe(Campo.FECHA_DOCUMENTO),
    )
    CampoOpciones(
        titulo = R.string.documento_especialidad,
        elegida = opciones.especialidades.find { it.id == campos.especialidadId }?.nombre.orEmpty(),
        opciones = opciones.especialidades,
        nombre = { it.nombre },
        onElegir = { onCambio(campos.copy(especialidadId = it.id)) },
    )
    if (opciones.puedeSerPrivado) {
        Interruptor(
            titulo = R.string.documento_privado,
            detalle = R.string.documento_privado_detalle,
            activo = campos.privado,
            habilitado = true,
            onCambio = { onCambio(campos.copy(privado = it)) },
        )
    }
}

/** Texto libre y opcional. Las sugerencias evitan escribir la misma parte de varias formas. */
@Composable
private fun CampoParteCuerpo(valor: String, usadas: List<String>, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
        label = { Text(stringResource(R.string.documento_parte_cuerpo)) },
        supportingText = { Text(stringResource(R.string.documento_parte_cuerpo_ayuda)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        singleLine = true,
    )
    val clave = valor.claveDeTexto()
    val sugeridas = usadas.filter { it != valor && it.claveDeTexto().startsWith(clave) }.take(MAXIMO_SUGERENCIAS)
    if (sugeridas.isNotEmpty()) {
        FlowRow(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sugeridas.forEach {
                SuggestionChip(
                    onClick = { onCambio(it) },
                    label = { Text(it) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

private const val MAXIMO_SUGERENCIAS = 6

/** Muestra la opción elegida y, al tocarla, la lista de las demás. */
@Composable
private fun <T> CampoOpciones(
    @StringRes titulo: Int,
    elegida: String,
    opciones: List<T>,
    nombre: (T) -> String,
    onElegir: (T) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = opciones.isNotEmpty(), role = Role.DropdownList) { abierto = true }
                .heightIn(min = 64.dp)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(titulo), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = elegida,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(nombre(opcion)) },
                    onClick = {
                        abierto = false
                        onElegir(opcion)
                    },
                )
            }
        }
    }
}

@Composable
private fun Error(@StringRes texto: Int) {
    Text(
        text = stringResource(texto),
        modifier = Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}
