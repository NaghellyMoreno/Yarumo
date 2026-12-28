package com.naghellymoreno.yarumo.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.naghellymoreno.yarumo.data.entidad.CursorSyncEntidad

@Dao
interface CursorSyncDao {
    /** Nulo si la tabla nunca se ha sincronizado. */
    @Query("SELECT ultimo_seq FROM cursores_sync WHERE tabla = :tabla")
    suspend fun obtenerUltimoSeq(tabla: String): Long?

    @Upsert
    suspend fun guardar(cursor: CursorSyncEntidad)
}
