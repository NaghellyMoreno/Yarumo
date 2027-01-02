package com.naghellymoreno.yarumo.data.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

/** Una especialidad con los ajustes del grupo ya aplicados. */
data class EspecialidadDelGrupo(
    val id: UUID,
    @ColumnInfo(name = "grupo_id") val grupoId: UUID?,
    val nombre: String,
    val orden: Int,
    val activa: Boolean,
)

@Dao
interface EspecialidadDao : EscrituraDao<EspecialidadEntidad> {
    /** Las globales con los ajustes del grupo y las propias del grupo, en orden. */
    @Query(
        """
        SELECT e.id, e.grupo_id, COALESCE(a.nombre_visible, e.nombre) AS nombre,
            COALESCE(a.orden, e.orden) AS orden, COALESCE(a.activa, e.activa) AS activa
        FROM especialidades e
        LEFT JOIN ajustes_especialidad a ON a.especialidad_id = e.id
            AND a.grupo_id = :grupoId AND a.eliminado_en IS NULL AND e.grupo_id IS NULL
        WHERE (e.grupo_id IS NULL OR e.grupo_id = :grupoId) AND e.eliminado_en IS NULL
        ORDER BY 4, 3
        """,
    )
    fun observarDelGrupo(grupoId: UUID): Flow<List<EspecialidadDelGrupo>>

    @Query("SELECT * FROM especialidades WHERE id = :id AND eliminado_en IS NULL")
    fun observar(id: UUID): Flow<EspecialidadEntidad?>

    @Query("SELECT * FROM especialidades WHERE id = :id")
    override suspend fun obtenerConEliminadas(id: UUID): EspecialidadEntidad?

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
