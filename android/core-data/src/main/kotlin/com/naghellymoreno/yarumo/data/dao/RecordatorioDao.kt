package com.naghellymoreno.yarumo.data.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Upsert
import com.naghellymoreno.yarumo.data.entidad.RecordatorioEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordatorioDao {
    @Query("SELECT * FROM recordatorios WHERE pendiente_id = :pendienteId")
    fun observar(pendienteId: UUID): Flow<RecordatorioEntidad?>

    /** Solo los que todavía pueden avisar: con alguno activo y de un pendiente por hacer y con fecha. */
    @Query(
        """
        SELECT r.*, p.fecha_hora, p.todo_el_dia
        FROM recordatorios r JOIN pendientes p ON p.id = r.pendiente_id
        WHERE p.estado = 'pendiente' AND p.fecha_hora IS NOT NULL AND p.eliminado_en IS NULL
            AND (r.un_dia_antes OR r.dos_horas_antes OR r.a_la_hora)
        ORDER BY p.fecha_hora, p.id
        """,
    )
    suspend fun obtenerActivos(): List<RecordatorioActivoFila>

    @Upsert
    suspend fun guardar(recordatorio: RecordatorioEntidad)

    @Query("UPDATE recordatorios SET atendido_hasta = :hasta WHERE pendiente_id = :pendienteId")
    suspend fun marcarAtendidos(pendienteId: UUID, hasta: Instant)
}

data class RecordatorioActivoFila(
    @Embedded val recordatorio: RecordatorioEntidad,
    @ColumnInfo(name = "fecha_hora") val fechaHora: Instant,
    @ColumnInfo(name = "todo_el_dia") val todoElDia: Boolean,
)
