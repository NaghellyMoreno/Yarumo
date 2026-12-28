package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

enum class OperacionOutbox { INSERTAR, ACTUALIZAR, ELIMINAR }

/** Cambio local pendiente de enviar al servidor (sección 8.1). El envío llega en T-33. */
@Entity(tableName = "outbox")
data class OutboxEntidad(
    /** Autoincremental: conserva el orden de escritura y nunca reutiliza un número. */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tabla: String,
    @ColumnInfo(name = "registro_id") val registroId: UUID,
    val operacion: OperacionOutbox,
    @ColumnInfo(name = "carga_json") val cargaJson: String,
    @ColumnInfo(name = "creado_en") val creadoEn: Instant,
    val intentos: Int = 0,
)
