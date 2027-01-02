package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoEnLista
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoria
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.modelo.agruparPartesCuerpo
import com.naghellymoreno.yarumo.domain.modelo.claveDeTexto
import com.naghellymoreno.yarumo.domain.modelo.palabrasDeBusqueda
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAuditoria
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class RepositorioEspecialidadesEnMemoria : RepositorioEspecialidades {
    var fallarAlGuardar = false
    private val especialidades = MutableStateFlow(ESPECIALIDADES_INICIALES.associateBy { it.id })

    private val ajustes = MutableStateFlow<Map<Pair<GrupoId, EspecialidadId>, Especialidad>>(emptyMap())

    override fun observarDelGrupo(grupoId: GrupoId): Flow<List<Especialidad>> =
        combine(especialidades, ajustes) { mapa, ajustadas ->
            mapa.values.filter { it.grupoId == null || it.grupoId == grupoId }
                .map { ajustadas[grupoId to it.id] ?: it }
                .sortedWith(compareBy({ it.orden }, { it.nombre }))
        }

    override fun observar(id: EspecialidadId): Flow<Especialidad?> = especialidades.map { it[id] }

    override suspend fun guardar(grupoId: GrupoId, especialidades: List<Especialidad>) {
        if (fallarAlGuardar) throw IOException("Fallo simulado")
        val (globales, propias) = especialidades.partition { it.grupoId == null }
        this.especialidades.update { mapa -> mapa + propias.associateBy { it.id } }
        ajustes.update { mapa -> mapa + globales.associateBy { grupoId to it.id } }
    }
}

class RepositorioDocumentosEnMemoria : RepositorioDocumentos {
    var fallarAlAgregar = false
    private val documentos = MutableStateFlow<Map<DocumentoId, Documento>>(emptyMap())
    val todos get() = documentos.value.values.toList()

    override fun observarTipos(): Flow<List<TipoDocumento>> = flowOf(TIPOS_DOCUMENTO_INICIALES)

    override fun observar(id: DocumentoId): Flow<Documento?> = documentos.map { it[id] }

    override fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Documento>> =
        documentos.map { mapa -> mapa.values.filter { it.pacienteId == pacienteId } }

    override fun buscar(
        pacienteId: PersonaId,
        filtro: FiltroDocumentos,
        conPrivados: Boolean,
    ): Flow<List<DocumentoEnLista>> = documentos.map { mapa ->
        mapa.values
            .filter { it.pacienteId == pacienteId && (conPrivados || !it.metadatos.privado) && it.cumple(filtro) }
            .map {
                DocumentoEnLista(
                    it.id, it.metadatos.tipoId, it.metadatos.titulo, it.metadatos.fechaDocumento,
                    it.metadatos.privado, it.formato, it.estadoProceso,
                )
            }
    }

    private fun Documento.cumple(filtro: FiltroDocumentos): Boolean {
        val tipo = TIPOS_DOCUMENTO_INICIALES.first { it.id == metadatos.tipoId }
        val palabras = listOfNotNull(metadatos.titulo, tipo.nombre, textoExtraido)
            .flatMap { it.palabrasDeBusqueda() }
        val fecha = metadatos.fechaDocumento
        return filtro.texto.palabrasDeBusqueda().all { buscada -> palabras.any { it.startsWith(buscada) } } &&
            (filtro.tipos.isEmpty() || tipo.id in filtro.tipos) &&
            (filtro.especialidades.isEmpty() || metadatos.especialidadId in filtro.especialidades) &&
            (filtro.desde?.let { fecha != null && fecha >= it } ?: true) &&
            (filtro.hasta?.let { fecha != null && fecha <= it } ?: true) &&
            (filtro.partesCuerpo.isEmpty() ||
                metadatos.parteCuerpo?.claveDeTexto() in filtro.partesCuerpo.map { it.claveDeTexto() }) &&
            (!filtro.soloImagenDiagnostica || tipo.esImagenDiagnostica)
    }

    override fun observarPartesCuerpo(pacienteId: PersonaId, conPrivados: Boolean): Flow<List<String>> =
        observarDelPaciente(pacienteId).map { lista ->
            val visibles = lista.filter { conPrivados || !it.metadatos.privado }
            agruparPartesCuerpo(visibles.mapNotNull { it.metadatos.parteCuerpo }.groupingBy { it }.eachCount())
        }

    override suspend fun estaRegistrado(id: DocumentoId): Boolean = id in documentos.value

    override suspend fun agregar(documento: Documento) {
        if (fallarAlAgregar) throw IOException("Fallo simulado")
        documentos.update { it + (documento.id to documento) }
    }

    override suspend fun actualizarMetadatos(id: DocumentoId, metadatos: MetadatosDocumento) =
        documentos.update { it + (id to it.getValue(id).copy(metadatos = metadatos)) }
}

class RepositorioPendientesEnMemoria : RepositorioPendientes {
    private val pendientes = MutableStateFlow<Map<PendienteId, Pendiente>>(emptyMap())
    val todos get() = pendientes.value.values.toList()

    override fun observar(id: PendienteId): Flow<Pendiente?> = pendientes.map { it[id] }

    override fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Pendiente>> =
        pendientes.map { mapa -> mapa.values.filter { it.pacienteId == pacienteId } }

    override suspend fun guardar(pendiente: Pendiente) =
        pendientes.update { it + (pendiente.id to pendiente) }
}

class RepositorioAntecedentesEnMemoria(
    private val personas: RepositorioPersonas,
) : RepositorioAntecedentes {
    private val antecedentes = MutableStateFlow<List<Antecedente>>(emptyList())
    val todos get() = antecedentes.value

    override fun observarDePersona(personaId: PersonaId): Flow<List<Antecedente>> =
        antecedentes.map { lista -> lista.filter { it.personaId == personaId } }

    override fun observarDelGrupoPorEspecialidad(
        grupoId: GrupoId,
        especialidadId: EspecialidadId,
    ): Flow<List<Antecedente>> =
        combine(antecedentes, personas.observarDelGrupo(grupoId)) { lista, delGrupo ->
            val ids = delGrupo.map { it.id }.toSet()
            lista.filter { it.personaId in ids && it.especialidadId == especialidadId }
        }

    override suspend fun guardar(antecedente: Antecedente) = antecedentes.update { it + antecedente }
}

class RepositorioAuditoriaEnMemoria : RepositorioAuditoria {
    var fallar = false
    val eventos = mutableListOf<EventoAuditoria>()

    override suspend fun registrar(evento: EventoAuditoria) {
        if (fallar) throw IOException("Fallo simulado")
        eventos += evento
    }
}
