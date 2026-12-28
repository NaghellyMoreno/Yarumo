package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.AccesoDao
import com.naghellymoreno.yarumo.data.dao.GrupoFamiliarDao
import com.naghellymoreno.yarumo.data.dao.PersonaDao
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioPersonasRoom @Inject constructor(
    private val grupos: GrupoFamiliarDao,
    private val personas: PersonaDao,
    private val accesos: AccesoDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioPersonas {
    override fun observarGrupo(id: GrupoId): Flow<GrupoFamiliar?> =
        grupos.observar(id.valor).map { it?.aDominio() }

    override fun observar(id: PersonaId): Flow<Persona?> =
        personas.observar(id.valor).map { it?.aDominio() }

    override fun observarDelGrupo(grupoId: GrupoId): Flow<List<Persona>> =
        personas.observarDelGrupo(grupoId.valor).map { filas -> filas.map { it.aDominio() } }

    override suspend fun guardarGrupo(grupo: GrupoFamiliar) =
        escritura.guardar("grupos_familiares", grupos, grupo.id.valor) { _, sync -> grupo.aEntidad(sync) }

    override suspend fun guardar(persona: Persona) =
        escritura.guardar("personas", personas, persona.id.valor) { _, sync -> persona.aEntidad(sync) }

    override suspend fun guardarPaciente(persona: Persona, accesoInicial: Acceso) = escritura.enTransaccion {
        guardar(persona)
        escritura.guardar("accesos", accesos, accesoInicial.id.valor) { _, sync -> accesoInicial.aEntidad(sync) }
    }
}
