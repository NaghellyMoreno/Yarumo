package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "documentos",
    indices = [
        Index("paciente_id"),
        Index("especialidad_id"),
        Index("fecha_documento"),
        Index("eliminado_en"),
    ],
)
data class DocumentoEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "paciente_id") val pacienteId: UUID,
    @ColumnInfo(name = "especialidad_id") val especialidadId: UUID,
    @ColumnInfo(name = "tipo_id") val tipoId: UUID,
    val titulo: String,
    @ColumnInfo(name = "fecha_documento") val fechaDocumento: LocalDate?,
    @ColumnInfo(name = "parte_cuerpo") val parteCuerpo: String?,
    @ColumnInfo(name = "ruta_archivo") val rutaArchivo: String,
    val mime: String,
    @ColumnInfo(name = "tamano_bytes") val tamanoBytes: Long,
    val sha256: String,
    @ColumnInfo(name = "texto_extraido") val textoExtraido: String?,
    val privado: Boolean,
    @ColumnInfo(name = "estado_proceso") val estadoProceso: EstadoProceso,
    @ColumnInfo(name = "creado_por") val creadoPor: UUID,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
