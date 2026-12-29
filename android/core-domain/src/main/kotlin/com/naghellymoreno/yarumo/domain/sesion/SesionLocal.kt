package com.naghellymoreno.yarumo.domain.sesion

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId

/** Quién usa este celular, en qué grupo y qué paciente eligió por última vez. */
data class SesionLocal(
    val usuarioId: UsuarioId,
    val grupoId: GrupoId,
    val ultimoPacienteId: PersonaId? = null,
) {
    /** Quien creó el grupo es su administrador hasta que exista el inicio de sesión (T-32). */
    val actor: Actor get() = Actor(usuarioId, Rol.ADMINISTRADOR)
}
