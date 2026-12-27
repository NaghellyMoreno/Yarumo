package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Antecedentes de todas las personas del grupo en una especialidad.
 *
 * Todavía no distingue parentescos (T-60): si el grupo tiene pacientes sin relación entre sí,
 * incluye los de ambas familias. La pantalla debe mostrar de quién es cada uno.
 */
class ListarAntecedentesPorEspecialidad(private val antecedentes: RepositorioAntecedentes) {

    operator fun invoke(
        actor: Actor,
        grupoId: GrupoId,
        especialidadId: EspecialidadId,
    ): Flow<List<Antecedente>> =
        antecedentes.observarDelGrupoPorEspecialidad(grupoId, especialidadId).map { lista ->
            lista.filter { PoliticaAcceso.puedeVerRegistro(actor.rol, it.privado) }
        }
}
