package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** Cómo ve un grupo una especialidad global (ADR 0010). Lo nulo conserva el valor global. */
@Entity(
    tableName = "ajustes_especialidad",
    indices = [
        Index("grupo_id", "especialidad_id", unique = true),
        Index("eliminado_en"),
    ],
)
data class AjusteEspecialidadEntidad(
    @PrimaryKey override val id: UUID,
    @ColumnInfo(name = "grupo_id") val grupoId: UUID,
    @ColumnInfo(name = "especialidad_id") val especialidadId: UUID,
    @ColumnInfo(name = "nombre_visible") val nombreVisible: String?,
    val orden: Int?,
    val activa: Boolean,
    @Embedded override val sync: ColumnasSync,
) : FilaSincronizable {
    companion object {
        /**
         * Se calcula y no es UUID v7: así dos celulares sin conexión crean la misma fila y no
         * chocan con la restricción única del servidor.
         */
        fun idPara(grupoId: UUID, especialidadId: UUID): UUID =
            UUID.nameUUIDFromBytes("$grupoId/$especialidadId".toByteArray())
    }
}
