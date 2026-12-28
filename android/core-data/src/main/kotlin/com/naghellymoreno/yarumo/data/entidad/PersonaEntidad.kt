package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "personas",
    indices = [
        Index("grupo_id"),
        Index("eliminado_en"),
    ],
)
data class PersonaEntidad(
    @PrimaryKey val id: UUID,
    @ColumnInfo(name = "grupo_id") val grupoId: UUID,
    val nombres: String,
    val apellidos: String,
    val sexo: Sexo,
    @ColumnInfo(name = "fecha_nacimiento") val fechaNacimiento: LocalDate?,
    val fallecido: Boolean,
    @ColumnInfo(name = "fecha_fallecimiento") val fechaFallecimiento: LocalDate?,
    @ColumnInfo(name = "es_paciente") val esPaciente: Boolean,
    val notas: String?,
    @Embedded val sync: ColumnasSync,
)
