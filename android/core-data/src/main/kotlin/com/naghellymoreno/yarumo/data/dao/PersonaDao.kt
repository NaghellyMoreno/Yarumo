package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.PersonaEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonaDao : EscrituraDao<PersonaEntidad> {
    @Query("SELECT * FROM personas WHERE id = :id AND eliminado_en IS NULL")
    fun observar(id: UUID): Flow<PersonaEntidad?>

    @Query(
        """
        SELECT * FROM personas
        WHERE grupo_id = :grupoId AND eliminado_en IS NULL
        ORDER BY nombres, apellidos, id
        """,
    )
    fun observarDelGrupo(grupoId: UUID): Flow<List<PersonaEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM personas WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): PersonaEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE personas
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
