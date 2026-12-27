package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import kotlinx.coroutines.flow.Flow

/** Las lecturas incluyen los privados; quien consulta aplica PoliticaAcceso. */
interface RepositorioAntecedentes {
    fun observarDePersona(personaId: PersonaId): Flow<List<Antecedente>>

    fun observarDelGrupoPorEspecialidad(
        grupoId: GrupoId,
        especialidadId: EspecialidadId,
    ): Flow<List<Antecedente>>

    suspend fun guardar(antecedente: Antecedente)
}
