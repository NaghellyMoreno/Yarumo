package com.naghellymoreno.yarumo.domain.modelo

import java.time.LocalDate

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
)
