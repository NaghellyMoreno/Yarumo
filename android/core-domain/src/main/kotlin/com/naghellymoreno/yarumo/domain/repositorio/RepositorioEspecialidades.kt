package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import kotlinx.coroutines.flow.Flow

interface RepositorioEspecialidades {
    /** Las globales con los ajustes del grupo y las propias, en orden. Incluye las ocultas. */
    fun observarDelGrupo(grupoId: GrupoId): Flow<List<Especialidad>>

    /** Sin los ajustes de ningún grupo: sirve para saber si existe. */
    fun observar(id: EspecialidadId): Flow<Especialidad?>

    /** Guarda todas o ninguna. Las globales no cambian: se guarda el ajuste del grupo. */
    suspend fun guardar(grupoId: GrupoId, especialidades: List<Especialidad>)
}
