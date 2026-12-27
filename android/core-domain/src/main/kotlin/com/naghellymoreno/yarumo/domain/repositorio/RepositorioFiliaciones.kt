package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import kotlinx.coroutines.flow.Flow

/** Aristas del grafo familiar: filiaciones y parejas. */
interface RepositorioFiliaciones {
    fun observarDelGrupo(grupoId: GrupoId): Flow<List<Filiacion>>

    fun observarParejasDelGrupo(grupoId: GrupoId): Flow<List<Pareja>>

    suspend fun guardar(filiacion: Filiacion)

    suspend fun guardarPareja(pareja: Pareja)
}
