package com.naghellymoreno.yarumo.feature.archivos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.feature.documentos.DocumentoResumen
import com.naghellymoreno.yarumo.feature.documentos.Miniatura
import com.naghellymoreno.yarumo.feature.personas.enTexto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo

/** Solo crea y carga las miniaturas de las celdas visibles. */
@Composable
internal fun CuadriculaDocumentos(
    documentos: List<DocumentoResumen>,
    conocida: (DocumentoId) -> String?,
    miniatura: suspend (DocumentoId) -> String?,
    onDocumento: (DocumentoId) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = modifier.fillMaxSize(),
        // Abajo queda libre el espacio del botón Agregar.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(documentos, key = { it.id.valor.toString() }, contentType = { "documento" }) {
            Celda(it, conocida, miniatura, onDocumento)
        }
    }
}

@Composable
private fun Celda(
    documento: DocumentoResumen,
    conocida: (DocumentoId) -> String?,
    miniatura: suspend (DocumentoId) -> String?,
    onDocumento: (DocumentoId) -> Unit,
) {
    val ruta by produceState(conocida(documento.id), documento.id) { value = miniatura(documento.id) }
    TarjetaYarumo {
        // Al tocarla o con TalkBack, la celda entera es un solo control.
        Column(Modifier.clickable { onDocumento(documento.id) }) {
            Miniatura(ruta, documento.formato, Modifier.fillMaxWidth().aspectRatio(1f))
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = documento.titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Detalle(documento.tipo)
                Detalle(documento.fecha?.enTexto() ?: stringResource(R.string.documento_sin_fecha))
                if (documento.privado) Detalle(stringResource(R.string.documento_privado))
            }
        }
    }
}

@Composable
private fun Detalle(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
