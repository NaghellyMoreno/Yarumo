package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.FiliacionEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface FiliacionDao : EscrituraDao<FiliacionEntidad> {
    /** Omite las aristas en las que alguna de las dos personas está eliminada. */
    @Query(
        """
        SELECT f.* FROM filiaciones f
        INNER JOIN personas a ON a.id = f.hijo_id AND a.eliminado_en IS NULL
        INNER JOIN personas b ON b.id = f.progenitor_id AND b.eliminado_en IS NULL
        WHERE a.grupo_id = :grupoId AND f.eliminado_en IS NULL
        ORDER BY f.id
        """,
    )
    fun observarDelGrupo(grupoId: UUID): Flow<List<FiliacionEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM filiaciones WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): FiliacionEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE filiaciones
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
