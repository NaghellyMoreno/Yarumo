package com.naghellymoreno.yarumo.domain.modelo

enum class Rol { ADMINISTRADOR, COLABORADOR, LECTOR }

enum class EstadoAcceso { ACTIVO, REVOCADO }

/** El acceso se concede por paciente, no por cuenta (sección 2). */
data class Acceso(
    val id: AccesoId,
    val pacienteId: PersonaId,
    val usuarioId: UsuarioId,
    val rol: Rol,
    val estado: EstadoAcceso,
)
