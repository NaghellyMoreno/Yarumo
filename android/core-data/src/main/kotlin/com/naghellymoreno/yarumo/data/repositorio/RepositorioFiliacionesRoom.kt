package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.FiliacionDao
import com.naghellymoreno.yarumo.data.dao.ParejaDao
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioFiliacionesRoom @Inject constructor(
    private val filiaciones: FiliacionDao,
    private val parejas: ParejaDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioFiliaciones {
    override fun observarDelGrupo(grupoId: GrupoId): Flow<List<Filiacion>> =
        filiaciones.observarDelGrupo(grupoId.valor).map { filas -> filas.map { it.aDominio() } }

    override fun observarParejasDelGrupo(grupoId: GrupoId): Flow<List<Pareja>> =
        parejas.observarDelGrupo(grupoId.valor).map { filas -> filas.map { it.aDominio() } }

    override suspend fun guardar(filiacion: Filiacion) =
        escritura.guardar("filiaciones", filiaciones, filiacion.id.valor) { _, sync -> filiacion.aEntidad(sync) }

    override suspend fun guardarPareja(pareja: Pareja) =
        escritura.guardar("parejas", parejas, pareja.id.valor) { _, sync -> pareja.aEntidad(sync) }
}
