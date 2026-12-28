package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Último `seq_servidor` recibido de cada tabla (sección 8.2). */
@Entity(tableName = "cursores_sync")
data class CursorSyncEntidad(
    @PrimaryKey val tabla: String,
    @ColumnInfo(name = "ultimo_seq") val ultimoSeq: Long,
)
