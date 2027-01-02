package com.naghellymoreno.yarumo.feature.visor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import coil3.size.Size
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import java.io.File

@Composable
fun VisorScreen(viewModel: VisorViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (val actual = estado) {
        VisorViewModel.Estado.Cargando -> Cargando()
        VisorViewModel.Estado.NoExiste -> AvisoVisor(R.string.error_documento_no_encontrado)
        VisorViewModel.Estado.SinArchivo -> AvisoVisor(R.string.error_archivo_no_disponible)
        is VisorViewModel.Estado.Listo -> Column(Modifier.fillMaxSize()) {
            Text(
                text = actual.titulo,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            when (actual.formato) {
                FormatoArchivo.PDF -> PaginasPdf(actual.ruta, actual.titulo, Modifier.weight(1f))
                FormatoArchivo.JPEG, FormatoArchivo.PNG -> Foto(actual.ruta, actual.titulo, Modifier.weight(1f))
            }
        }
    }
}

/** La foto en su tamaño real: al guardarla ya se redujo a 2000 px por el lado mayor. */
@Composable
private fun Foto(ruta: String, titulo: String, modifier: Modifier) {
    val contexto = LocalContext.current
    val zoom = remember(ruta) { EstadoZoom() }
    var estado by remember(ruta) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val pedido = remember(ruta) {
        ImageRequest.Builder(contexto)
            .data(File(ruta))
            .size(Size.ORIGINAL)
            .allowRgb565(false)
            // Sacaría todas las miniaturas de la memoria.
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    }
    Box(modifier.fillMaxSize().gestosDeZoom(zoom), contentAlignment = Alignment.Center) {
        if (estado is AsyncImagePainter.State.Error) {
            AvisoVisor(R.string.visor_ilegible)
        } else {
            AsyncImage(
                model = pedido,
                contentDescription = titulo,
                modifier = Modifier.fillMaxSize().conZoom(zoom),
                onState = { estado = it },
            )
            if (estado !is AsyncImagePainter.State.Success) CircularProgressIndicator()
        }
    }
}
