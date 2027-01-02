package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.EventoAuditoriaEntidad

@Dao
interface AuditoriaDao {
    @Insert
    suspend fun agregar(evento: EventoAuditoriaEntidad)

    /** Los más antiguos primero. */
    @Query("SELECT * FROM auditoria_por_enviar ORDER BY en, id LIMIT :limite")
    suspend fun obtenerLote(limite: Int): List<EventoAuditoriaEntidad>
}
