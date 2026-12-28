package com.naghellymoreno.yarumo.data.entidad

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "grupos_familiares",
    indices = [
        Index("eliminado_en"),
    ],
)
data class GrupoFamiliarEntidad(
    @PrimaryKey val id: UUID,
    val nombre: String,
    @Embedded val sync: ColumnasSync,
)
