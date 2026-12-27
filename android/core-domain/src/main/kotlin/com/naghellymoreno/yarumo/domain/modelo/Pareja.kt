package com.naghellymoreno.yarumo.domain.modelo

import java.time.LocalDate

/** El orden de las dos personas no tiene significado. */
data class Pareja(
    val id: ParejaId,
    val personaAId: PersonaId,
    val personaBId: PersonaId,
    val desde: LocalDate?,
    val hasta: LocalDate?,
) {
    fun une(una: PersonaId, otra: PersonaId): Boolean =
        (personaAId == una && personaBId == otra) || (personaAId == otra && personaBId == una)

    fun estaVigente(hoy: LocalDate): Boolean = hasta == null || !hasta.isBefore(hoy)
}
