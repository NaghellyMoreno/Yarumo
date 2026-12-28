package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.AntecedenteEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface AntecedenteDao : EscrituraDao<AntecedenteEntidad> {
    @Query(
        """
        SELECT * FROM antecedentes
        WHERE persona_id = :personaId AND eliminado_en IS NULL
        ORDER BY condicion, id
        """,
    )
    fun observarDePersona(personaId: UUID): Flow<List<AntecedenteEntidad>>

    /** Omite los antecedentes de personas eliminadas. */
    @Query(
        """
        SELECT a.* FROM antecedentes a
        INNER JOIN personas p ON p.id = a.persona_id AND p.eliminado_en IS NULL
        WHERE p.grupo_id = :grupoId AND a.especialidad_id = :especialidadId
            AND a.eliminado_en IS NULL
        ORDER BY a.condicion, a.id
        """,
    )
    fun observarDelGrupoPorEspecialidad(
        grupoId: UUID,
        especialidadId: UUID,
    ): Flow<List<AntecedenteEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM antecedentes WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): AntecedenteEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE antecedentes
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
