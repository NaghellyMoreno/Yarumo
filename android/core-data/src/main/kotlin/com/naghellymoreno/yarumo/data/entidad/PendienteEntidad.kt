package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import java.time.Instant
import java.util.UUID

@Entity(
    tableName = "pendientes",
    indices = [
        Index("paciente_id"),
        Index("especialidad_id"),
        Index("fecha_hora"),
        Index("eliminado_en"),
    ],
)
data class PendienteEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "paciente_id") val pacienteId: UUID,
    @ColumnInfo(name = "especialidad_id") val especialidadId: UUID,
    val tipo: TipoPendiente,
    val titulo: String,
    @ColumnInfo(name = "fecha_hora") val fechaHora: Instant?,
    val lugar: String?,
    val notas: String?,
    val estado: EstadoPendiente,
    /** Extracción de IA que lo propuso (etapa 4). El dominio aún no la usa. */
    @ColumnInfo(name = "extraccion_id") val extraccionId: UUID?,
    @ColumnInfo(name = "documento_origen_id") val documentoOrigenId: UUID?,
    @ColumnInfo(name = "todo_el_dia", defaultValue = "0") val todoElDia: Boolean,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
