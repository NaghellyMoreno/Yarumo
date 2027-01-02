package com.naghellymoreno.yarumo.feature.visor

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import java.io.File
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private sealed interface Apertura {
    data object Abriendo : Apertura

    data class Fallida(@param:StringRes val texto: Int) : Apertura

    data class Lista(val lector: LectorPdf) : Apertura
}

/** Una página a la vez, con botones para pasar y zoom con los dedos o con doble toque. */
@Composable
internal fun PaginasPdf(ruta: String, titulo: String, modifier: Modifier = Modifier) {
    val apertura by produceState<Apertura>(Apertura.Abriendo, ruta) {
        val lector = LectorPdf(File(ruta))
        try {
            value = when (lector.abrir()) {
                null -> Apertura.Lista(lector)
                LectorPdf.Falla.CON_CONTRASENA -> Apertura.Fallida(R.string.visor_con_contrasena)
                LectorPdf.Falla.ILEGIBLE -> Apertura.Fallida(R.string.visor_ilegible)
            }
            awaitCancellation()
        } finally {
            lector.cerrar()
        }
    }
    when (val actual = apertura) {
        Apertura.Abriendo -> Cargando(modifier)
        is Apertura.Fallida -> AvisoVisor(actual.texto, modifier)
        is Apertura.Lista -> Paginas(actual.lector, titulo, modifier)
    }
}

@Composable
private fun Paginas(lector: LectorPdf, titulo: String, modifier: Modifier) {
    var pagina by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier) {
        Pagina(lector, pagina, titulo, Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { pagina-- }, enabled = pagina > 0) {
                Icon(painterResource(R.drawable.ic_anterior), stringResource(R.string.visor_anterior))
            }
            Text(
                text = stringResource(R.string.visor_pagina, pagina + 1, lector.paginas),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyLarge,
            )
            IconButton(onClick = { pagina++ }, enabled = pagina < lector.paginas - 1) {
                Icon(painterResource(R.drawable.ic_siguiente), stringResource(R.string.visor_siguiente))
            }
        }
    }
}

/**
 * Hay a lo sumo dos imágenes del tamaño de la vista: la página completa, que se estira mientras se mueven
 * los dedos, y encima la parte visible dibujada de nuevo, nítida, cuando se quedan quietos.
 */
@Composable
private fun Pagina(lector: LectorPdf, pagina: Int, titulo: String, modifier: Modifier) {
    val zoom = remember(pagina) { EstadoZoom() }
    var completa by remember(pagina) { mutableStateOf<Bitmap?>(null) }
    var nitida by remember(pagina) { mutableStateOf<Bitmap?>(null) }
    var danada by remember(pagina) { mutableStateOf(false) }

    LaunchedEffect(lector, pagina, zoom.tamano) {
        val (ancho, alto) = zoom.tamano.width to zoom.tamano.height
        if (ancho == 0 || alto == 0) return@LaunchedEffect
        completa = lector.dibujar(pagina, LectorPdf.Vista(ancho, alto))
        danada = completa == null
        snapshotFlow { zoom.escala to zoom.desplazamiento }.collectLatest { (escala, desplazamiento) ->
            nitida = null
            if (escala > 1f) {
                delay(QUIETO_MS)
                nitida = lector.dibujar(
                    pagina, LectorPdf.Vista(ancho, alto, escala, desplazamiento.x, desplazamiento.y),
                )
            }
        }
    }

    Box(modifier.fillMaxSize().gestosDeZoom(zoom), contentAlignment = Alignment.Center) {
        val fondo = completa
        when {
            danada -> AvisoVisor(R.string.visor_pagina_ilegible)
            fondo == null -> CircularProgressIndicator()
            else -> Image(
                fondo.asImageBitmap(),
                contentDescription = stringResource(R.string.visor_imagen_pagina, pagina + 1, titulo),
                modifier = Modifier.fillMaxSize().conZoom(zoom),
            )
        }
        nitida?.let { Image(it.asImageBitmap(), contentDescription = null, Modifier.fillMaxSize()) }
    }
}

@Composable
internal fun Cargando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
internal fun AvisoVisor(@StringRes texto: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(texto),
        modifier = modifier.padding(24.dp).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyLarge,
    )
}

private const val QUIETO_MS = 150L
