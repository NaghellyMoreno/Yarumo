package com.naghellymoreno.yarumo.domain.modelo

/**
 * Usuario que ejecuta un caso de uso, con el rol que tiene para esa operación.
 *
 * Quien llama obtiene [rol] del acceso activo al paciente. Para parientes usa el rol
 * más alto del usuario en el grupo, y quien crea el grupo actúa como administrador.
 */
data class Actor(
    val usuarioId: UsuarioId,
    val rol: Rol,
)
