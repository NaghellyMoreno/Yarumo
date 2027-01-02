package com.naghellymoreno.yarumo.feature.visor

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

/** Un punto `p` de la vista se dibuja en `p * escala + desplazamiento`. */
@Stable
internal class EstadoZoom {
    var tamano by mutableStateOf(IntSize.Zero)
        private set
    var escala by mutableFloatStateOf(1f)
        private set
    var desplazamiento by mutableStateOf(Offset.Zero)
        private set

    fun medir(nuevo: IntSize) {
        if (nuevo != tamano) reiniciar()
        tamano = nuevo
    }

    fun reiniciar() {
        escala = 1f
        desplazamiento = Offset.Zero
    }

    /** Acerca o aleja dejando [centro] bajo los dedos, sin mostrar nada fuera de la vista. */
    fun transformar(centro: Offset, arrastre: Offset, zoom: Float) {
        val nueva = (escala * zoom).coerceIn(1f, MAXIMA)
        val libre = centro - (centro - desplazamiento) * (nueva / escala) + arrastre
        escala = nueva
        desplazamiento = Offset(
            libre.x.coerceIn(tamano.width * (1 - nueva), 0f),
            libre.y.coerceIn(tamano.height * (1 - nueva), 0f),
        )
    }

    /** Doble toque: acerca en ese punto o vuelve a mostrar todo. */
    fun alternar(punto: Offset) =
        if (escala > 1f) reiniciar() else transformar(punto, Offset.Zero, DOBLE_TOQUE)

    companion object {
        const val MAXIMA = 6f
        const val DOBLE_TOQUE = 2.5f
    }
}

/** Para el contenedor: recibe los gestos y recorta lo que se sale. */
internal fun Modifier.gestosDeZoom(estado: EstadoZoom): Modifier = this
    .clipToBounds()
    .onSizeChanged(estado::medir)
    .pointerInput(estado) {
        detectTransformGestures { centro, arrastre, zoom, _ -> estado.transformar(centro, arrastre, zoom) }
    }
    .pointerInput(estado) { detectTapGestures(onDoubleTap = estado::alternar) }

/** Para lo que se dibuja dentro. Lee el estado al dibujar: moverlo no recompone la pantalla. */
internal fun Modifier.conZoom(estado: EstadoZoom): Modifier = graphicsLayer {
    transformOrigin = TransformOrigin(0f, 0f)
    scaleX = estado.escala
    scaleY = estado.escala
    translationX = estado.desplazamiento.x
    translationY = estado.desplazamiento.y
}
