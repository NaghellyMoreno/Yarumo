package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.Rol
import java.util.UUID

@Entity(
    tableName = "accesos",
    indices = [
        Index("paciente_id"),
        Index("usuario_id"),
        Index("eliminado_en"),
    ],
)
data class AccesoEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "paciente_id") val pacienteId: UUID,
    @ColumnInfo(name = "usuario_id") val usuarioId: UUID,
    val rol: Rol,
    val estado: EstadoAcceso,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable
