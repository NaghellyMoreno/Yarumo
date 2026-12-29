package com.naghellymoreno.yarumo.domain.modelo

import java.time.LocalDate
import java.time.Period

enum class Sexo { MASCULINO, FEMENINO, NO_ESPECIFICADO }

data class Persona(
    val id: PersonaId,
    val grupoId: GrupoId,
    val nombres: String,
    val apellidos: String,
    val sexo: Sexo,
    val fechaNacimiento: LocalDate?,
    val fallecido: Boolean,
    val fechaFallecimiento: LocalDate?,
    val esPaciente: Boolean,
    val notas: String?,
) {
    /** Años cumplidos, o los que tenía al fallecer. `null` si falta la fecha que se necesita. */
    fun edad(hoy: LocalDate): Int? {
        val nacimiento = fechaNacimiento ?: return null
        val hasta = if (fallecido) fechaFallecimiento ?: return null else hoy
        return Period.between(nacimiento, hasta).years
    }
}
