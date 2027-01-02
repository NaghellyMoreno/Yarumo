package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.ConsultaDocumentos
import com.naghellymoreno.yarumo.data.dao.DocumentoDao
import com.naghellymoreno.yarumo.data.dao.PalabraBuscada
import com.naghellymoreno.yarumo.data.dao.TipoDocumentoDao
import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.CargaJson
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoEnLista
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.modelo.agruparPartesCuerpo
import com.naghellymoreno.yarumo.domain.modelo.claveDeTexto
import com.naghellymoreno.yarumo.domain.modelo.palabrasDeBusqueda
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class RepositorioDocumentosRoom @Inject constructor(
    private val documentos: DocumentoDao,
    private val tipos: TipoDocumentoDao,
    private val escritura: EscrituraConOutbox,
) : RepositorioDocumentos {
    override fun observarTipos(): Flow<List<TipoDocumento>> =
        tipos.observarTodos().map { filas -> filas.map { it.aDominio() } }

    override fun observar(id: DocumentoId): Flow<Documento?> =
        documentos.observar(id.valor).map { it?.aDominio() }

    override fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Documento>> =
        documentos.observarDelPaciente(pacienteId.valor).map { filas -> filas.map { it.aDominio() } }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun buscar(
        pacienteId: PersonaId,
        filtro: FiltroDocumentos,
        conPrivados: Boolean,
    ): Flow<List<DocumentoEnLista>> = combine(
        observarTipos(),
        documentos.observarPartesCuerpo(pacienteId.valor, conPrivados),
    ) { catalogo, partes -> filtro.aConsulta(pacienteId, conPrivados, catalogo, partes.map { it.parte }) }
        .distinctUntilChanged()
        .flatMapLatest(documentos::buscar)
        .map { filas -> filas.map { it.aDominio() } }

    override fun observarPartesCuerpo(pacienteId: PersonaId, conPrivados: Boolean): Flow<List<String>> =
        documentos.observarPartesCuerpo(pacienteId.valor, conPrivados)
            .map { filas -> agruparPartesCuerpo(filas.associate { it.parte to it.usos }) }

    override suspend fun estaRegistrado(id: DocumentoId): Boolean =
        documentos.obtenerConEliminadas(id.valor) != null

    /** Falla si el id ya existe: el archivo de un documento es inmutable (sección 8.3). */
    override suspend fun agregar(documento: Documento) =
        escritura.guardar("documentos", documentos, documento.id.valor) { anterior, sync ->
            check(anterior == null) { "El documento ya existe" }
            documento.aEntidad(sync)
        }

    override suspend fun actualizarMetadatos(id: DocumentoId, metadatos: MetadatosDocumento) =
        escritura.enTransaccion {
            val ahora = escritura.ahora()
            val cambiadas = documentos.actualizarMetadatos(
                id = id.valor,
                especialidadId = metadatos.especialidadId.valor,
                tipoId = metadatos.tipoId.valor,
                titulo = metadatos.titulo,
                fechaDocumento = metadatos.fechaDocumento,
                parteCuerpo = metadatos.parteCuerpo,
                privado = metadatos.privado,
                ahora = ahora,
            )
            check(cambiadas == 1) { "El documento no existe o está eliminado" }
            val fila = checkNotNull(documentos.obtenerConEliminadas(id.valor))
            escritura.registrar(
                tabla = "documentos",
                id = id.valor,
                operacion = OperacionOutbox.ACTUALIZAR,
                cargaJson = CargaJson.metadatos(fila),
                ahora = ahora,
            )
        }
}

/**
 * SQLite no sabe comparar sin tildes: aquí se buscan los tipos y las partes del cuerpo que coinciden,
 * y la consulta recibe sus valores tal como están guardados.
 */
private fun FiltroDocumentos.aConsulta(
    pacienteId: PersonaId,
    conPrivados: Boolean,
    catalogo: List<TipoDocumento>,
    partesUsadas: List<String>,
): ConsultaDocumentos {
    val palabrasPorTipo = catalogo.associate { it.id.valor to it.nombre.palabrasDeBusqueda() }
    val diagnosticas = catalogo.filter { it.esImagenDiagnostica }.map { it.id }.toSet()
    val elegidos = when {
        !soloImagenDiagnostica -> tipos.ifEmpty { null }
        tipos.isEmpty() -> diagnosticas
        else -> tipos intersect diagnosticas
    }
    val claves = partesCuerpo.map { it.claveDeTexto() }.toSet()
    return ConsultaDocumentos(
        pacienteId = pacienteId.valor,
        conPrivados = conPrivados,
        palabras = texto.palabrasDeBusqueda().map { palabra ->
            PalabraBuscada(
                palabra,
                palabrasPorTipo.filterValues { suyas -> suyas.any { it.startsWith(palabra) } }.keys.toList(),
            )
        },
        tipos = elegidos?.map { it.valor },
        especialidades = especialidades.ifEmpty { null }?.map { it.valor },
        partesCuerpo = claves.ifEmpty { null }?.let { partesUsadas.filter { parte -> parte.claveDeTexto() in claves } },
        desde = desde,
        hasta = hasta,
    )
}
