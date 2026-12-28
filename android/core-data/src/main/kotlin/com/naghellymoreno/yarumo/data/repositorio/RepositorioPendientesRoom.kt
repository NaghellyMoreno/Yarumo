package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.PendienteDao
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioPendientesRoom @Inject constructor(
    private val pendientes: PendienteDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioPendientes {
    override fun observar(id: PendienteId): Flow<Pendiente?> =
        pendientes.observar(id.valor).map { it?.aDominio() }

    override fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Pendiente>> =
        pendientes.observarDelPaciente(pacienteId.valor).map { filas -> filas.map { it.aDominio() } }

    override suspend fun guardar(pendiente: Pendiente) =
        escritura.guardar("pendientes", pendientes, pendiente.id.valor) { anterior, sync ->
            pendiente.aEntidad(sync, extraccionId = anterior?.extraccionId)
        }
}
