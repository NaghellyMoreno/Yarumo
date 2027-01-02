package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

/** Recordatorios de un pendiente en este celular. No es una tabla de 7.1: nunca pasa por la outbox. */
@Entity(tableName = "recordatorios")
data class RecordatorioEntidad(
    @PrimaryKey @ColumnInfo(name = "pendiente_id") val pendienteId: UUID,
    @ColumnInfo(name = "un_dia_antes") val unDiaAntes: Boolean,
    @ColumnInfo(name = "dos_horas_antes") val dosHorasAntes: Boolean,
    @ColumnInfo(name = "a_la_hora") val aLaHora: Boolean,
    @ColumnInfo(name = "atendido_hasta") val atendidoHasta: Instant,
)
