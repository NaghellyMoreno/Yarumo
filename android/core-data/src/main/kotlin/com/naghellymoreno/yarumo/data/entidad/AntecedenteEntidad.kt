package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import java.util.UUID

@Entity(
    tableName = "antecedentes",
    indices = [
        Index("persona_id"),
        Index("especialidad_id"),
        Index("eliminado_en"),
    ],
)
data class AntecedenteEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "persona_id") val personaId: UUID,
    val condicion: String,
    val cie10: String?,
    @ColumnInfo(name = "edad_diagnostico") val edadDiagnostico: Int?,
    @ColumnInfo(name = "especialidad_id") val especialidadId: UUID,
    @ColumnInfo(name = "causa_muerte") val causaMuerte: Boolean,
    val fuente: FuenteAntecedente,
    @ColumnInfo(name = "documento_id") val documentoId: UUID?,
    val privado: Boolean,
    val notas: String?,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
