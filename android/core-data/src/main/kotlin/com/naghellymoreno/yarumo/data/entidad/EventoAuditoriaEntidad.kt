package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.AccionAuditoria
import java.time.Instant
import java.util.UUID

/**
 * Evento por enviar a `auditoria` (7.1), con sus mismas columnas. El envío llega con T-36.
 *
 * No va en la outbox: el servidor aún no acepta eventos de la app, y como la outbox se envía en
 * orden, uno rechazado detendría los demás cambios.
 */
@Entity(tableName = "auditoria_por_enviar")
data class EventoAuditoriaEntidad(
    @PrimaryKey val id: UUID,
    @ColumnInfo(name = "usuario_id") val usuarioId: UUID,
    val accion: AccionAuditoria,
    /** Nombre de la tabla del registro, como en el servidor. */
    val entidad: String,
    @ColumnInfo(name = "entidad_id") val entidadId: UUID,
    val en: Instant,
)
