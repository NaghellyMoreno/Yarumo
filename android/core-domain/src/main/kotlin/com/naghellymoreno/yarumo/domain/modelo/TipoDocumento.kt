package com.naghellymoreno.yarumo.domain.modelo

data class TipoDocumento(
    val id: TipoDocumentoId,
    val nombre: String,
    val esImagenDiagnostica: Boolean,
)
