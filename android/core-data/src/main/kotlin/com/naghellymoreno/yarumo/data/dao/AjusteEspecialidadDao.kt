package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface AjusteEspecialidadDao : EscrituraDao<AjusteEspecialidadEntidad> {
    @Query("SELECT * FROM ajustes_especialidad WHERE grupo_id = :grupoId AND eliminado_en IS NULL")
    fun observarDelGrupo(grupoId: UUID): Flow<List<AjusteEspecialidadEntidad>>

    @Query("SELECT * FROM ajustes_especialidad WHERE id = :id")
    override suspend fun obtenerConEliminadas(id: UUID): AjusteEspecialidadEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE ajustes_especialidad
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
