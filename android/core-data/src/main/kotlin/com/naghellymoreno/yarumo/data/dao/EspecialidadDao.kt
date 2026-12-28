package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface EspecialidadDao : EscrituraDao<EspecialidadEntidad> {
    @Query("SELECT * FROM especialidades WHERE eliminado_en IS NULL ORDER BY orden, nombre")
    fun observarTodas(): Flow<List<EspecialidadEntidad>>

    @Query("SELECT * FROM especialidades WHERE id = :id AND eliminado_en IS NULL")
    fun observar(id: UUID): Flow<EspecialidadEntidad?>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM especialidades WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): EspecialidadEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE especialidades
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
