package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.AccesoDao
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAccesos
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioAccesosRoom @Inject constructor(
    private val accesos: AccesoDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioAccesos {
    override fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Acceso>> =
        accesos.observarDelPaciente(pacienteId.valor).map { filas -> filas.map { it.aDominio() } }

    override fun observarDelUsuario(usuarioId: UsuarioId): Flow<List<Acceso>> =
        accesos.observarDelUsuario(usuarioId.valor).map { filas -> filas.map { it.aDominio() } }

    override suspend fun guardar(acceso: Acceso) =
        escritura.guardar("accesos", accesos, acceso.id.valor) { _, sync -> acceso.aEntidad(sync) }
}
