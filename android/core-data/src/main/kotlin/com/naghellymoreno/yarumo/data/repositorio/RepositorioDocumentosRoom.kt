package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.DocumentoDao
import com.naghellymoreno.yarumo.data.dao.TipoDocumentoDao
import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.data.mapeador.aDominio
import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.sync.CargaJson
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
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
