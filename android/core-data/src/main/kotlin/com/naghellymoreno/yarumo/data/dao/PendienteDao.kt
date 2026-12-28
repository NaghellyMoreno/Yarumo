package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.PendienteEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface PendienteDao : EscrituraDao<PendienteEntidad> {
    @Query("SELECT * FROM pendientes WHERE id = :id AND eliminado_en IS NULL")
    fun observar(id: UUID): Flow<PendienteEntidad?>

    /** Del más próximo al más lejano. Los que no tienen fecha van al final. */
    @Query(
        """
        SELECT * FROM pendientes
        WHERE paciente_id = :pacienteId AND eliminado_en IS NULL
        ORDER BY fecha_hora IS NULL, fecha_hora, id
        """,
    )
    fun observarDelPaciente(pacienteId: UUID): Flow<List<PendienteEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM pendientes WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): PendienteEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE pendientes
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
