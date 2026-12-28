package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import java.time.Instant
import java.util.UUID

/** Columnas de sincronización que lleva toda tabla sincronizable (sección 7). */
data class ColumnasSync(
    @ColumnInfo(name = "creado_en") val creadoEn: Instant,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Instant,
    /** Borrado lógico: la fila se conserva para que el borrado también se sincronice. */
    @ColumnInfo(name = "eliminado_en") val eliminadoEn: Instant? = null,
    val version: Long = 1,
    /** Lo asigna el servidor. Es nulo hasta que la fila baja por primera vez. */
    @ColumnInfo(name = "seq_servidor") val seqServidor: Long? = null,
)

/** Lo que tienen en común las filas de toda tabla sincronizable. */
interface FilaSincronizable {
    val id: UUID
    val sync: ColumnasSync
}
