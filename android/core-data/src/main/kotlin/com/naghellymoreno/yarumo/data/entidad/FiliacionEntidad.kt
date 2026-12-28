package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import java.util.UUID

@Entity(
    tableName = "filiaciones",
    indices = [
        Index("hijo_id"),
        Index("progenitor_id"),
        Index("eliminado_en"),
    ],
)
data class FiliacionEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "hijo_id") val hijoId: UUID,
    @ColumnInfo(name = "progenitor_id") val progenitorId: UUID,
    val tipo: TipoFiliacion,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
