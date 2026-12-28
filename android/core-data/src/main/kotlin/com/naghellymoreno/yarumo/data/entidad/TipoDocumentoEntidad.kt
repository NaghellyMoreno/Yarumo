package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "tipos_documento",
    indices = [
        Index("eliminado_en"),
    ],
)
data class TipoDocumentoEntidad(
    @PrimaryKey override val id: UUID,
    val nombre: String,
    @ColumnInfo(name = "es_imagen_diagnostica") val esImagenDiagnostica: Boolean,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
