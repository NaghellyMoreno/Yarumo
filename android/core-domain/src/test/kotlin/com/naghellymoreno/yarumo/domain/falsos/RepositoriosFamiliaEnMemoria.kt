package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.AccesoId
import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAccesos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class RepositorioAccesosEnMemoria : RepositorioAccesos {
    private val accesos = MutableStateFlow<Map<AccesoId, Acceso>>(emptyMap())
    val todos get() = accesos.value.values.toList()

    override fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Acceso>> =
        accesos.map { mapa -> mapa.values.filter { it.pacienteId == pacienteId } }

    override fun observarDelUsuario(usuarioId: UsuarioId): Flow<List<Acceso>> =
        accesos.map { mapa -> mapa.values.filter { it.usuarioId == usuarioId } }

    override suspend fun guardar(acceso: Acceso) = accesos.update { it + (acceso.id to acceso) }
}

class RepositorioPersonasEnMemoria(
    private val accesos: RepositorioAccesos = RepositorioAccesosEnMemoria(),
) : RepositorioPersonas {
    private val grupos = MutableStateFlow<Map<GrupoId, GrupoFamiliar>>(emptyMap())
    private val personas = MutableStateFlow<Map<PersonaId, Persona>>(emptyMap())
    val todas get() = personas.value.values.toList()

    override fun observarGrupo(id: GrupoId): Flow<GrupoFamiliar?> = grupos.map { it[id] }

    override fun observar(id: PersonaId): Flow<Persona?> = personas.map { it[id] }

    override fun observarDelGrupo(grupoId: GrupoId): Flow<List<Persona>> =
        personas.map { mapa -> mapa.values.filter { it.grupoId == grupoId } }

    override suspend fun guardarGrupo(grupo: GrupoFamiliar) = grupos.update { it + (grupo.id to grupo) }

    override suspend fun guardar(persona: Persona) = personas.update { it + (persona.id to persona) }

    override suspend fun guardarPaciente(persona: Persona, accesoInicial: Acceso) {
        guardar(persona)
        accesos.guardar(accesoInicial)
    }
}

class RepositorioFiliacionesEnMemoria(
    private val personas: RepositorioPersonas,
) : RepositorioFiliaciones {
    private val filiaciones = MutableStateFlow<List<Filiacion>>(emptyList())
    private val parejas = MutableStateFlow<List<Pareja>>(emptyList())
    val todas get() = filiaciones.value
    val todasLasParejas get() = parejas.value

    override fun observarDelGrupo(grupoId: GrupoId): Flow<List<Filiacion>> =
        combine(filiaciones, personas.observarDelGrupo(grupoId)) { lista, delGrupo ->
            val ids = delGrupo.map { it.id }.toSet()
            lista.filter { it.hijoId in ids }
        }

    override fun observarParejasDelGrupo(grupoId: GrupoId): Flow<List<Pareja>> =
        combine(parejas, personas.observarDelGrupo(grupoId)) { lista, delGrupo ->
            val ids = delGrupo.map { it.id }.toSet()
            lista.filter { it.personaAId in ids }
        }

    override suspend fun guardar(filiacion: Filiacion) = filiaciones.update { it + filiacion }

    override suspend fun guardarPareja(pareja: Pareja) = parejas.update { it + pareja }
}
