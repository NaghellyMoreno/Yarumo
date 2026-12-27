package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import kotlinx.coroutines.flow.Flow

interface RepositorioEspecialidades {
    fun observarTodas(): Flow<List<Especialidad>>

    fun observar(id: EspecialidadId): Flow<Especialidad?>

    suspend fun guardar(especialidad: Especialidad)
}
