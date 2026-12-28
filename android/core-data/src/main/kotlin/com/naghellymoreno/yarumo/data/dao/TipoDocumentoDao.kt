package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.TipoDocumentoEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface TipoDocumentoDao : EscrituraDao<TipoDocumentoEntidad> {
    /** Por id: los ids fijos de la semilla siguen el orden de RF-03. */
    @Query("SELECT * FROM tipos_documento WHERE eliminado_en IS NULL ORDER BY id")
    fun observarTodos(): Flow<List<TipoDocumentoEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM tipos_documento WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): TipoDocumentoEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE tipos_documento
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
