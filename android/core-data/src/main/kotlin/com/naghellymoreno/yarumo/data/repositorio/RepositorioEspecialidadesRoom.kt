package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.AjusteEspecialidadDao
import com.naghellymoreno.yarumo.data.dao.EspecialidadDao
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioEspecialidadesRoom @Inject constructor(
    private val especialidades: EspecialidadDao,
    private val ajustes: AjusteEspecialidadDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioEspecialidades {
    override fun observarDelGrupo(grupoId: GrupoId): Flow<List<Especialidad>> =
        especialidades.observarDelGrupo(grupoId.valor).map { filas -> filas.map { it.aDominio() } }

    override fun observar(id: EspecialidadId): Flow<Especialidad?> =
        especialidades.observar(id.valor).map { it?.aDominio() }

    override suspend fun guardar(grupoId: GrupoId, especialidades: List<Especialidad>) =
        escritura.enTransaccion {
            especialidades.forEach { if (it.grupoId == null) guardarAjuste(grupoId, it) else guardarPropia(grupoId, it) }
        }

    private suspend fun guardarPropia(grupoId: GrupoId, especialidad: Especialidad) {
        check(especialidad.grupoId == grupoId) { "La especialidad es de otro grupo" }
        escritura.guardar("especialidades", especialidades, especialidad.id.valor) { anterior, sync ->
            check(anterior == null || anterior.grupoId == grupoId.valor) { "Una especialidad no cambia de grupo" }
            especialidad.aEntidad(sync)
        }
    }

    private suspend fun guardarAjuste(grupoId: GrupoId, especialidad: Especialidad) {
        val global = especialidades.obtenerConEliminadas(especialidad.id.valor)
        check(global != null && global.grupoId == null) { "Solo se ajustan las especialidades globales" }
        val id = AjusteEspecialidadEntidad.idPara(grupoId.valor, global.id)
        escritura.guardar("ajustes_especialidad", ajustes, id) { _, sync ->
            AjusteEspecialidadEntidad(
                id = id,
                grupoId = grupoId.valor,
                especialidadId = global.id,
                nombreVisible = especialidad.nombre.takeIf { it != global.nombre },
                orden = especialidad.orden.takeIf { it != global.orden },
                activa = especialidad.activa,
                sync = sync,
            )
        }
    }
}
