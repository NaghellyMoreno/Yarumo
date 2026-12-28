package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.ParejaEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface ParejaDao : EscrituraDao<ParejaEntidad> {
    /** Omite las aristas en las que alguna de las dos personas está eliminada. */
    @Query(
        """
        SELECT p.* FROM parejas p
        INNER JOIN personas a ON a.id = p.persona_a_id AND a.eliminado_en IS NULL
        INNER JOIN personas b ON b.id = p.persona_b_id AND b.eliminado_en IS NULL
        WHERE a.grupo_id = :grupoId AND p.eliminado_en IS NULL
        ORDER BY p.id
        """,
    )
    fun observarDelGrupo(grupoId: UUID): Flow<List<ParejaEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM parejas WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): ParejaEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE parejas
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
