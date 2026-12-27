package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import kotlinx.coroutines.flow.Flow

interface RepositorioPersonas {
    fun observarGrupo(id: GrupoId): Flow<GrupoFamiliar?>

    fun observar(id: PersonaId): Flow<Persona?>

    fun observarDelGrupo(grupoId: GrupoId): Flow<List<Persona>>

    suspend fun guardarGrupo(grupo: GrupoFamiliar)

    suspend fun guardar(persona: Persona)

    /** Guarda ambos en una sola transacción: un paciente nunca queda sin administrador. */
    suspend fun guardarPaciente(persona: Persona, accesoInicial: Acceso)
}
