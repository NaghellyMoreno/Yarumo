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
    /** Viene de [FuenteRol] y no se guarda. Quien creó el grupo es su administrador hasta T-32. */
    val rol: Rol = Rol.ADMINISTRADOR,
) {
    val actor: Actor get() = Actor(usuarioId, rol)
}
