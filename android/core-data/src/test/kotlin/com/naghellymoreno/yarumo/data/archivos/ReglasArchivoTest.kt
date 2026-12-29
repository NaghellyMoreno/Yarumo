package com.naghellymoreno.yarumo.data.archivos

import com.naghellymoreno.yarumo.data.archivos.ReglasArchivo.RESERVA_BYTES
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReglasArchivoTest {
    private val limite = 52_428_800L

    @Test
    fun `acepta 50 MB exactos y rechaza un byte más`() {
        assertNull(ReglasArchivo.errorAntesDeCopiar(limite, Long.MAX_VALUE))
        assertEquals(
            ErrorDominio.ArchivoMuyGrande(limite),
            ReglasArchivo.errorAntesDeCopiar(limite + 1, Long.MAX_VALUE),
        )
    }

    @Test
    fun `el espacio debe alcanzar para el archivo y la reserva`() {
        assertNull(ReglasArchivo.errorAntesDeCopiar(1_000, RESERVA_BYTES + 1_000))
        assertEquals(
            ErrorDominio.EspacioInsuficiente,
            ReglasArchivo.errorAntesDeCopiar(1_000, RESERVA_BYTES + 999),
        )
    }

    @Test
    fun `sin tamaño informado exige al menos la reserva`() {
        assertNull(ReglasArchivo.errorAntesDeCopiar(null, RESERVA_BYTES))
        assertEquals(ErrorDominio.EspacioInsuficiente, ReglasArchivo.errorAntesDeCopiar(null, RESERVA_BYTES - 1))
    }

    @Test
    fun `reconoce un PDF por su contenido`() {
        assertTrue(ReglasArchivo.esPdf("%PDF-1.7\n".toByteArray()))
        assertTrue(ReglasArchivo.esPdf("\n\n%PDF-1.4".toByteArray()))
        assertFalse(ReglasArchivo.esPdf("Informe.pdf".toByteArray()))
        assertFalse(ReglasArchivo.esPdf(ByteArray(0)))
    }

    @Test
    fun `la muestra nunca deja la foto por debajo del lado máximo`() {
        fun muestra(ancho: Int, alto: Int) = ProcesadorFotos.calcularMuestra(ancho, alto, 2000)
        assertEquals(1, muestra(800, 600))
        assertEquals(1, muestra(3999, 3000))
        assertEquals(2, muestra(4000, 3000))
        assertEquals(2, muestra(3000, 4000))
        assertEquals(4, muestra(8160, 6120))
    }
}
