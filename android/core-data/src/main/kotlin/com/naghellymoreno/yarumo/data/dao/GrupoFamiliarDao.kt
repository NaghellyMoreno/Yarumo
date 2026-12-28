package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.GrupoFamiliarEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface GrupoFamiliarDao : EscrituraDao<GrupoFamiliarEntidad> {
    @Query("SELECT * FROM grupos_familiares WHERE id = :id AND eliminado_en IS NULL")
    fun observar(id: UUID): Flow<GrupoFamiliarEntidad?>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM grupos_familiares WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): GrupoFamiliarEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE grupos_familiares
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
