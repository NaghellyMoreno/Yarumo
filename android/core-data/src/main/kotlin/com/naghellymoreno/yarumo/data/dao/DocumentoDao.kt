package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.naghellymoreno.yarumo.data.entidad.DocumentoEntidad
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentoDao : EscrituraDao<DocumentoEntidad> {
    @Query("SELECT * FROM documentos WHERE id = :id AND eliminado_en IS NULL")
    fun observar(id: UUID): Flow<DocumentoEntidad?>

    /** Del más reciente al más antiguo. Los que no tienen fecha van al final. */
    @Query(
        """
        SELECT * FROM documentos
        WHERE paciente_id = :pacienteId AND eliminado_en IS NULL
        ORDER BY fecha_documento DESC, id DESC
        """,
    )
    fun observarDelPaciente(pacienteId: UUID): Flow<List<DocumentoEntidad>>

    /** Para la galería: ver [ConsultaDocumentos]. Del más reciente al más antiguo. */
    fun buscar(consulta: ConsultaDocumentos): Flow<List<DocumentoEnListaFila>> = ejecutar(consulta.aSql())

    /** Solo la usa [buscar]. El índice FTS cambia siempre junto con `documentos`. */
    @RawQuery(observedEntities = [DocumentoEntidad::class])
    fun ejecutar(consulta: SupportSQLiteQuery): Flow<List<DocumentoEnListaFila>>

    @Query(
        """
        SELECT parte_cuerpo AS parte, COUNT(*) AS usos FROM documentos
        WHERE paciente_id = :pacienteId AND eliminado_en IS NULL AND parte_cuerpo IS NOT NULL
            AND (privado = 0 OR :conPrivados)
        GROUP BY parte_cuerpo
        """,
    )
    fun observarPartesCuerpo(pacienteId: UUID, conPrivados: Boolean): Flow<List<UsoParteCuerpo>>

    /**
     * Cambia solo los metadatos: el archivo es inmutable (sección 8.3) y el estado del proceso
     * lo escribe la sincronización. Devuelve 0 si el documento no existe o está eliminado.
     */
    @Query(
        """
        UPDATE documentos
        SET especialidad_id = :especialidadId, tipo_id = :tipoId, titulo = :titulo,
            fecha_documento = :fechaDocumento, parte_cuerpo = :parteCuerpo, privado = :privado,
            actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun actualizarMetadatos(
        id: UUID,
        especialidadId: UUID,
        tipoId: UUID,
        titulo: String,
        fechaDocumento: LocalDate?,
        parteCuerpo: String?,
        privado: Boolean,
        ahora: Instant,
    ): Int

    @Query("SELECT * FROM documentos WHERE id = :id")
    override suspend fun obtenerConEliminadas(id: UUID): DocumentoEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE documentos
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
