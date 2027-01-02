package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "especialidades",
    indices = [
        Index("eliminado_en"),
    ],
)
data class EspecialidadEntidad(
    @PrimaryKey override val id: UUID,
    /** Nulo si es global: esas son de solo lectura (ADR 0010). */
    @ColumnInfo(name = "grupo_id") val grupoId: UUID?,
    val nombre: String,
    val orden: Int,
    val activa: Boolean,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
