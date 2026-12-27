package com.naghellymoreno.yarumo.domain.modelo

data class Especialidad(
    val id: EspecialidadId,
    val nombre: String,
    val orden: Int,
    val activa: Boolean = true,
)
