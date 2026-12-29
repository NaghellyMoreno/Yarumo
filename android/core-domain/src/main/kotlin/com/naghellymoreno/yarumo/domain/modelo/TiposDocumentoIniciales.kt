package com.naghellymoreno.yarumo.domain.modelo

import java.util.UUID

/** Tipos de RF-03, para la semilla. Los ids son fijos, igual que en [ESPECIALIDADES_INICIALES]. */
val TIPOS_DOCUMENTO_INICIALES: List<TipoDocumento> = listOf(
    tipo("00000000-0000-7000-8000-000000000201", "Radiografía", esImagenDiagnostica = true),
    tipo("00000000-0000-7000-8000-000000000202", "Tomografía", esImagenDiagnostica = true),
    tipo("00000000-0000-7000-8000-000000000203", "Resonancia", esImagenDiagnostica = true),
    tipo("00000000-0000-7000-8000-000000000204", "Ecografía", esImagenDiagnostica = true),
    tipo("00000000-0000-7000-8000-000000000205", "Laboratorio"),
    tipo("00000000-0000-7000-8000-000000000206", "Consulta"),
    tipo("00000000-0000-7000-8000-000000000207", "Fórmula médica"),
    tipo("00000000-0000-7000-8000-000000000208", "Orden"),
    tipo("00000000-0000-7000-8000-000000000209", "Procedimiento"),
    tipo("00000000-0000-7000-8000-000000000210", "Epicrisis"),
    tipo("00000000-0000-7000-8000-000000000211", "Otro"),
)

/** El que se propone al agregar un documento: "Otro". */
val TIPO_DOCUMENTO_OTRO: TipoDocumentoId = TIPOS_DOCUMENTO_INICIALES.last().id

private fun tipo(id: String, nombre: String, esImagenDiagnostica: Boolean = false) =
    TipoDocumento(TipoDocumentoId(UUID.fromString(id)), nombre, esImagenDiagnostica)
