package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "parejas",
    indices = [
        Index("persona_a_id"),
        Index("persona_b_id"),
        Index("eliminado_en"),
    ],
)
data class ParejaEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "persona_a_id") val personaAId: UUID,
    @ColumnInfo(name = "persona_b_id") val personaBId: UUID,
    val desde: LocalDate?,
    val hasta: LocalDate?,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
