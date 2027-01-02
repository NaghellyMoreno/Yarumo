package com.naghellymoreno.yarumo.feature.visor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EstadoZoomTest {
    private val zoom = EstadoZoom().apply { medir(IntSize(100, 200)) }

    @Test
    fun `acerca dejando quieto el punto entre los dedos`() {
        val centro = Offset(40f, 80f)
        zoom.transformar(centro, Offset.Zero, 2f)
        assertEquals(2f, zoom.escala)
        assertEquals(centro, centro * zoom.escala + zoom.desplazamiento)
    }

    @Test
    fun `respeta los límites de zoom y nunca deja un borde vacío`() {
        zoom.transformar(Offset.Zero, Offset.Zero, 100f)
        assertEquals(EstadoZoom.MAXIMA, zoom.escala)
        zoom.transformar(Offset.Zero, Offset(-9_999f, 9_999f), 1f)
        assertEquals(Offset(100 * (1 - EstadoZoom.MAXIMA), 0f), zoom.desplazamiento)
        zoom.transformar(Offset(50f, 50f), Offset(30f, 30f), 0.001f)
        assertEquals(1f to Offset.Zero, zoom.escala to zoom.desplazamiento)
    }

    @Test
    fun `el doble toque acerca y luego muestra todo, igual que girar el celular`() {
        zoom.alternar(Offset(10f, 10f))
        assertEquals(EstadoZoom.DOBLE_TOQUE, zoom.escala)
        zoom.alternar(Offset(10f, 10f))
        assertEquals(1f, zoom.escala)
        zoom.alternar(Offset(10f, 10f))
        zoom.medir(IntSize(200, 100))
        assertEquals(1f, zoom.escala)
    }
}
