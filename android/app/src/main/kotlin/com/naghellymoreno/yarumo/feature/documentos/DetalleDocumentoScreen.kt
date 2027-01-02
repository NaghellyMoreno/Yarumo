package com.naghellymoreno.yarumo.feature.documentos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.feature.personas.Dato
import com.naghellymoreno.yarumo.feature.personas.enTexto
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun DetalleDocumentoScreen(onAbrir: (DocumentoId) -> Unit, viewModel: DetalleDocumentoViewModel = hiltViewModel()) {
    val contexto = LocalContext.current
    val porCompartir by viewModel.porCompartir.collectAsStateWithLifecycle()
    LaunchedEffect(porCompartir) {
        porCompartir?.let {
            viewModel.alCompartir()
            contexto.compartir(it)
        }
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (val actual = estado) {
        DetalleDocumentoViewModel.Estado.Cargando -> Unit
        DetalleDocumentoViewModel.Estado.NoExiste -> Text(
            text = stringResource(R.string.error_documento_no_encontrado),
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        is DetalleDocumentoViewModel.Estado.Detalle ->
            DetalleDocumentoContenido(
                actual, viewModel::miniatura, onAbrir, viewModel::compartir, viewModel::cambiarEspecialidad,
            )
    }
}

@Composable
internal fun DetalleDocumentoContenido(
    detalle: DetalleDocumentoViewModel.Estado.Detalle,
    miniatura: suspend (DocumentoId) -> String?,
    onAbrir: (DocumentoId) -> Unit,
    onCompartir: () -> Unit,
    onEspecialidad: (EspecialidadId) -> Unit,
) {
    val documento = detalle.documento
    val ruta by produceState<String?>(null, documento.id) { value = miniatura(documento.id) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TituloPantalla(documento.titulo)
        Miniatura(ruta, documento.formato, Modifier.size(160.dp))
        Acciones(detalle, { onAbrir(documento.id) }, onCompartir, onEspecialidad)
        TarjetaYarumo {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Dato(R.string.documento_especialidad, detalle.especialidad)
                Dato(R.string.documento_tipo, documento.tipo)
                detalle.parteCuerpo?.let { Dato(R.string.documento_parte_cuerpo, it) }
                Dato(
                    R.string.documento_fecha,
                    documento.fecha?.enTexto() ?: stringResource(R.string.documento_sin_fecha),
                )
                Dato(R.string.documento_estado, stringResource(documento.estado.texto))
                if (documento.privado) {
                    Dato(R.string.documento_privado, stringResource(R.string.documento_privado_detalle))
                }
            }
        }
    }
}

/** Lo que se puede hacer con el documento. */
@Composable
private fun Acciones(
    detalle: DetalleDocumentoViewModel.Estado.Detalle,
    onAbrir: () -> Unit,
    onCompartir: () -> Unit,
    onEspecialidad: (EspecialidadId) -> Unit,
) {
    var confirmando by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BotonYarumo(stringResource(R.string.documento_abrir), onAbrir)
        BotonDiscreto(stringResource(R.string.documento_compartir), { confirmando = true })
        if (detalle.opciones.isNotEmpty()) CambiarEspecialidad(detalle.opciones, onEspecialidad)
    }
    if (confirmando) {
        ConfirmarCompartir(
            privado = detalle.documento.privado,
            onConfirmar = {
                confirmando = false
                onCompartir()
            },
            onCancelar = { confirmando = false },
        )
    }
    detalle.error?.let {
        Text(
            text = stringResource(it),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun CambiarEspecialidad(opciones: List<Especialidad>, onElegir: (EspecialidadId) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        BotonDiscreto(stringResource(R.string.documento_cambiar_especialidad), { abierto = true })
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { especialidad ->
                DropdownMenuItem(
                    text = { Text(especialidad.nombre) },
                    onClick = {
                        abierto = false
                        onElegir(especialidad.id)
                    },
                )
            }
        }
    }
}
