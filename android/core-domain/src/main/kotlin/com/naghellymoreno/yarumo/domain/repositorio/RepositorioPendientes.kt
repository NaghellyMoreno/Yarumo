package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import kotlinx.coroutines.flow.Flow

interface RepositorioPendientes {
    fun observar(id: PendienteId): Flow<Pendiente?>

    fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Pendiente>>

    suspend fun guardar(pendiente: Pendiente)
}
