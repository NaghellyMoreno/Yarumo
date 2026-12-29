package com.naghellymoreno.yarumo.data.archivos

import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio

/** Reglas que se comprueban antes de copiar, separadas de Android para poder probarlas. */
internal object ReglasArchivo {
    /** Espacio que siempre queda libre, para la base y para el JPEG que sale de cada foto. */
    const val RESERVA_BYTES = 20L * 1024 * 1024

    /** [tamanoBytes] es `null` si la otra app no lo informa; en ese caso el límite se aplica al copiar. */
    fun errorAntesDeCopiar(tamanoBytes: Long?, libresBytes: Long): ErrorDominio? = when {
        tamanoBytes != null && tamanoBytes > AgregarDocumento.MAXIMO_BYTES ->
            ErrorDominio.ArchivoMuyGrande(AgregarDocumento.MAXIMO_BYTES)
        libresBytes < (tamanoBytes ?: 0) + RESERVA_BYTES -> ErrorDominio.EspacioInsuficiente
        else -> null
    }

    /** Como los lectores de PDF, acepta que la firma no esté justo al inicio. */
    fun esPdf(inicio: ByteArray): Boolean = FIRMA_PDF in inicio.toString(Charsets.ISO_8859_1)

    const val BYTES_PARA_FIRMA = 1024
    private const val FIRMA_PDF = "%PDF-"
}
