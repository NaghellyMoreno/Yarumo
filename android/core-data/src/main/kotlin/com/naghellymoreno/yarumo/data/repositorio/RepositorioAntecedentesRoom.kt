package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.AntecedenteDao
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioAntecedentesRoom @Inject constructor(
    private val antecedentes: AntecedenteDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioAntecedentes {
    override fun observarDePersona(personaId: PersonaId): Flow<List<Antecedente>> =
        antecedentes.observarDePersona(personaId.valor).map { filas -> filas.map { it.aDominio() } }

    override fun observarDelGrupoPorEspecialidad(
        grupoId: GrupoId,
        especialidadId: EspecialidadId,
    ): Flow<List<Antecedente>> =
        antecedentes.observarDelGrupoPorEspecialidad(grupoId.valor, especialidadId.valor)
            .map { filas -> filas.map { it.aDominio() } }

    override suspend fun guardar(antecedente: Antecedente) =
        escritura.guardar("antecedentes", antecedentes, antecedente.id.valor) { _, sync ->
            antecedente.aEntidad(sync)
        }
}
