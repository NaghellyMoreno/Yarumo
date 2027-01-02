package com.naghellymoreno.yarumo.feature.documentos

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.feature.documentos.DocumentosViewModel.DocumentoResumen
import com.naghellymoreno.yarumo.feature.personas.enTexto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

/** Lista simple del paciente. Los filtros y la búsqueda llegan con T-17. */
@Composable
internal fun ListaDocumentos(
    documentos: List<DocumentoResumen>,
    miniatura: suspend (DocumentoId) -> String?,
    onDocumento: (DocumentoId) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Abajo queda libre el espacio del botón Agregar.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { TituloPantalla(stringResource(R.string.archivos_titulo)) }
        if (documentos.isEmpty()) {
            item {
                TarjetaYarumo {
                    Text(
                        text = stringResource(R.string.documentos_vacio),
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
        items(documentos, key = { it.id.valor.toString() }) { FilaDocumento(it, miniatura, onDocumento) }
    }
}

@Composable
internal fun FilaDocumento(
    documento: DocumentoResumen,
    miniatura: suspend (DocumentoId) -> String?,
    onDocumento: (DocumentoId) -> Unit,
) {
    val ruta by produceState<String?>(null, documento.id) { value = miniatura(documento.id) }
    TarjetaYarumo {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onDocumento(documento.id) }.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Miniatura(ruta, documento.formato, Modifier.size(72.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = documento.titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Detalle(documento.tipo, documento.fecha?.enTexto() ?: stringResource(R.string.documento_sin_fecha))
                val estado = stringResource(documento.estado.texto)
                if (documento.privado) {
                    Detalle(estado, stringResource(R.string.documento_privado))
                } else {
                    Detalle(estado)
                }
            }
        }
    }
}

@Composable
private fun Detalle(primero: String, segundo: String? = null) {
    Text(
        text = segundo?.let { stringResource(R.string.persona_datos_unidos, primero, it) } ?: primero,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@get:StringRes
internal val EstadoProceso.texto: Int
    get() = when (this) {
        EstadoProceso.GUARDADO_LOCAL -> R.string.estado_guardado_local
        EstadoProceso.SUBIENDO -> R.string.estado_subiendo
        EstadoProceso.EN_COLA_IA -> R.string.estado_en_cola_ia
        EstadoProceso.PROCESANDO -> R.string.estado_procesando
        EstadoProceso.POR_CONFIRMAR -> R.string.estado_por_confirmar
        EstadoProceso.LISTO -> R.string.estado_listo
        EstadoProceso.ERROR -> R.string.estado_error
    }
