package com.naghellymoreno.yarumo.domain.modelo

enum class FuenteAntecedente { DOCUMENTO, RELATO_FAMILIAR }

/** Se asocia a una persona, no a un paciente (RF-09). */
data class Antecedente(
    val id: AntecedenteId,
    val personaId: PersonaId,
    val condicion: String,
    val cie10: String?,
    val edadDiagnostico: Int?,
    val especialidadId: EspecialidadId,
    val causaMuerte: Boolean,
    val fuente: FuenteAntecedente,
    val documentoId: DocumentoId?,
    val privado: Boolean,
    val notas: String?,
)
