package com.naghellymoreno.yarumo.feature.archivos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

/** Pantalla 8: galería de informes y fotos del paciente elegido. */
@Composable
fun ArchivosScreen(onDocumento: (DocumentoId) -> Unit, viewModel: GaleriaViewModel = hiltViewModel()) {
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val resultados by viewModel.resultados.collectAsStateWithLifecycle()
    val opciones by viewModel.opciones.collectAsStateWithLifecycle()
    var eligiendo by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TituloPantalla(stringResource(R.string.archivos_titulo), Modifier.padding(horizontal = 16.dp))
        Buscador(filtro.texto) { viewModel.filtrar(filtro.copy(texto = it)) }
        ChipsFiltros(filtro, opciones, onCambio = viewModel::filtrar, onElegir = { eligiendo = true })
        resultados?.let { documentos ->
            Conteo(documentos.size)
            if (documentos.isEmpty()) {
                SinResultados(filtro != FiltroDocumentos(), viewModel::quitarFiltros)
            } else {
                CuadriculaDocumentos(
                    documentos, viewModel::miniaturaConocida, viewModel::miniatura, onDocumento, Modifier.weight(1f),
                )
            }
        }
    }

    if (eligiendo) {
        FiltrosHoja(
            filtro, opciones, resultados?.size, onCambio = viewModel::filtrar, onCerrar = { eligiendo = false },
        )
    }
}

@Composable
private fun Buscador(texto: String, onCambio: (String) -> Unit) {
    val foco = LocalFocusManager.current
    OutlinedTextField(
        value = texto,
        onValueChange = onCambio,
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
        label = { Text(stringResource(R.string.galeria_buscar)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_buscar), contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onCambio("") }) {
                    Icon(
                        painterResource(R.drawable.ic_cerrar),
                        contentDescription = stringResource(R.string.galeria_borrar_busqueda),
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
        singleLine = true,
    )
}

/** TalkBack lo anuncia al cambiar los filtros, aunque el foco siga en el buscador. */
@Composable
private fun Conteo(cantidad: Int) {
    Text(
        text = pluralStringResource(R.plurals.especialidad_documentos, cantidad, cantidad),
        modifier = Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SinResultados(hayFiltros: Boolean, onQuitar: () -> Unit) {
    TarjetaYarumo(Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (hayFiltros) R.string.galeria_sin_resultados else R.string.documentos_vacio),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (hayFiltros) BotonDiscreto(stringResource(R.string.galeria_quitar_filtros), onQuitar)
        }
    }
}
