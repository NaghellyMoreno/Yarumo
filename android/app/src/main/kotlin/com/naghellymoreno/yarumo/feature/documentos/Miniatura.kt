package com.naghellymoreno.yarumo.feature.documentos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import java.io.File

/**
 * Imagen de [ruta], o el ícono del formato si no hay. El texto de al lado ya describe el documento.
 * Coil la lee al tamaño en que se dibuja y guarda las recientes en una memoria limitada.
 */
@Composable
internal fun Miniatura(ruta: String?, formato: FormatoArchivo, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        // Queda debajo: la imagen lo tapa cuando termina de cargar.
        Icon(
            painterResource(if (formato == FormatoArchivo.PDF) R.drawable.ic_pdf else R.drawable.ic_imagen),
            contentDescription = null,
        )
        if (ruta != null) {
            AsyncImage(File(ruta), contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
