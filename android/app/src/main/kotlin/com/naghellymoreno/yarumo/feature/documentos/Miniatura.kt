package com.naghellymoreno.yarumo.feature.documentos

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Imagen de [ruta], o el ícono del formato si no hay. El texto de al lado ya describe el documento. */
@Composable
internal fun Miniatura(ruta: String?, formato: FormatoArchivo, modifier: Modifier = Modifier) {
    val imagen by produceState<ImageBitmap?>(null, ruta) {
        value = ruta?.let { withContext(Dispatchers.IO) { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    }
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        val actual = imagen
        if (actual == null) {
            Icon(
                painterResource(if (formato == FormatoArchivo.PDF) R.drawable.ic_pdf else R.drawable.ic_imagen),
                contentDescription = null,
            )
        } else {
            Image(actual, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
