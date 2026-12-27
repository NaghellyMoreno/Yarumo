package com.naghellymoreno.yarumo.domain.modelo

enum class TipoFiliacion { BIOLOGICA, ADOPTIVA }

/** Arista progenitor → hijo del grafo familiar (ADR 0005). */
data class Filiacion(
    val id: FiliacionId,
    val hijoId: PersonaId,
    val progenitorId: PersonaId,
    val tipo: TipoFiliacion,
)
