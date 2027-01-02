package com.naghellymoreno.yarumo.domain.modelo

/** Como la ve un grupo: si es global, con los ajustes que el grupo le hizo (ADR 0010). */
data class Especialidad(
    val id: EspecialidadId,
    val nombre: String,
    val orden: Int,
    val activa: Boolean = true,
    /** `null` si es global. Las propias solo existen para su grupo. */
    val grupoId: GrupoId? = null,
)
