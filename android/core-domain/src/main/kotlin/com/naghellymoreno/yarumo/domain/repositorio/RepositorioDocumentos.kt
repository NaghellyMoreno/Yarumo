package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import kotlinx.coroutines.flow.Flow

/** Las lecturas incluyen los privados; quien consulta aplica PoliticaAcceso. */
interface RepositorioDocumentos {
    fun observarTipos(): Flow<List<TipoDocumento>>

    fun observar(id: DocumentoId): Flow<Documento?>

    fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Documento>>

    /** También cuenta los eliminados: su archivo sigue siendo de un documento. */
    suspend fun estaRegistrado(id: DocumentoId): Boolean

    suspend fun agregar(documento: Documento)

    /** Escribe solo los metadatos, para no pisar el estado que cambia la sincronización. */
    suspend fun actualizarMetadatos(id: DocumentoId, metadatos: MetadatosDocumento)
}
