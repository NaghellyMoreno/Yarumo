package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.EspecialidadDao
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioEspecialidadesRoom @Inject constructor(
    private val especialidades: EspecialidadDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioEspecialidades {
    override fun observarTodas(): Flow<List<Especialidad>> =
        especialidades.observarTodas().map { filas -> filas.map { it.aDominio() } }

    override fun observar(id: EspecialidadId): Flow<Especialidad?> =
        especialidades.observar(id.valor).map { it?.aDominio() }

    override suspend fun guardar(especialidad: Especialidad) =
        escritura.guardar("especialidades", especialidades, especialidad.id.valor) { _, sync ->
            especialidad.aEntidad(sync)
        }
}
