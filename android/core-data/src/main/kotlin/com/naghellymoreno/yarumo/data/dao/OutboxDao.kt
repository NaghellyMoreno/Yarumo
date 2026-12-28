package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.naghellymoreno.yarumo.data.entidad.OutboxEntidad

@Dao
interface OutboxDao {
    /** Devuelve el id asignado. */
    @Insert
    suspend fun agregar(cambio: OutboxEntidad): Long

    /** Los cambios más antiguos primero, en el orden en que se deben enviar. */
    @Query("SELECT * FROM outbox ORDER BY id LIMIT :limite")
    suspend fun obtenerLote(limite: Int): List<OutboxEntidad>
}
