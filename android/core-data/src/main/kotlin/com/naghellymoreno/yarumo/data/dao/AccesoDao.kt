package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.AccesoEntidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface AccesoDao : EscrituraDao<AccesoEntidad> {
    // Los accesos revocados no son filas eliminadas: se devuelven con su estado.
    @Query("SELECT * FROM accesos WHERE paciente_id = :pacienteId AND eliminado_en IS NULL ORDER BY id")
    fun observarDelPaciente(pacienteId: UUID): Flow<List<AccesoEntidad>>

    @Query("SELECT * FROM accesos WHERE usuario_id = :usuarioId AND eliminado_en IS NULL ORDER BY id")
    fun observarDelUsuario(usuarioId: UUID): Flow<List<AccesoEntidad>>

    /** Incluye las eliminadas. Solo para escribir: las pantallas usan las lecturas con Flow. */
    @Query("SELECT * FROM accesos WHERE id = :id")
    suspend fun obtenerConEliminadas(id: UUID): AccesoEntidad?

    /** Borrado lógico. Devuelve 0 si la fila no existe o ya estaba eliminada. */
    @Query(
        """
        UPDATE accesos
        SET eliminado_en = :ahora, actualizado_en = :ahora, version = version + 1
        WHERE id = :id AND eliminado_en IS NULL
        """,
    )
    suspend fun eliminar(id: UUID, ahora: Instant): Int
}
