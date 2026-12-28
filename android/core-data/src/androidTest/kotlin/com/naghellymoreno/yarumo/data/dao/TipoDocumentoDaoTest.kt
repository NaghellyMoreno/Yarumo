package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.TipoDocumentoEntidad
import com.naghellymoreno.yarumo.data.soporte.tipoDocumento
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class TipoDocumentoDaoTest : PruebaDeDao<TipoDocumentoEntidad>() {
    override val dao get() = base.tipoDocumentoDao()
    override val fila = tipoDocumento(ID)
    override val modificada = fila.copy(nombre = "Otro ficticio", esImagenDiagnostica = true)

    override fun visibles(): Flow<List<TipoDocumentoEntidad>> = dao.observarTodos()
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun TipoDocumentoEntidad.columnasSync() = sync
}
