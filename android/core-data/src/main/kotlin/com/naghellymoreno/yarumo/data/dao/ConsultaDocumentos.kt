package com.naghellymoreno.yarumo.data.dao

import androidx.room.ColumnInfo
import androidx.sqlite.db.SimpleSQLiteQuery
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import java.time.LocalDate
import java.util.UUID

/** Las columnas que muestra una lista. Sin `texto_extraido`, que puede ser muy largo. */
data class DocumentoEnListaFila(
    val id: UUID,
    @ColumnInfo(name = "tipo_id") val tipoId: UUID,
    val titulo: String,
    @ColumnInfo(name = "fecha_documento") val fechaDocumento: LocalDate?,
    val privado: Boolean,
    val mime: String,
    @ColumnInfo(name = "estado_proceso") val estadoProceso: EstadoProceso,
)

/** Cuántos documentos usan un mismo texto en `parte_cuerpo`. */
data class UsoParteCuerpo(val parte: String, val usos: Int)

/** Una palabra buscada, sin tildes ni signos, y los tipos cuyo nombre la contiene. */
data class PalabraBuscada(val texto: String, val tipos: Collection<UUID>)

/** Filtros de la galería en términos de la base. `null` o vacío no limita, según cada campo. */
data class ConsultaDocumentos(
    val pacienteId: UUID,
    val conPrivados: Boolean,
    val palabras: List<PalabraBuscada> = emptyList(),
    /** `null` no limita; una lista vacía no encuentra nada. */
    val tipos: Collection<UUID>? = null,
    val especialidades: Collection<UUID>? = null,
    val partesCuerpo: Collection<String>? = null,
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null,
) {
    /** El SQL depende de los filtros activos, pero los valores siempre van como argumentos. */
    internal fun aSql(): SimpleSQLiteQuery {
        val condiciones = mutableListOf("paciente_id = ?", "eliminado_en IS NULL")
        val argumentos = mutableListOf<Any>(pacienteId.toString())

        fun exigir(condicion: String, vararg valores: Any) {
            condiciones += condicion
            argumentos.addAll(valores)
        }

        fun exigirAlguno(columna: String, valores: Collection<Any>?) {
            if (valores == null) return
            exigir("$columna IN (${valores.marcas()})", *valores.map { it.toString() }.toTypedArray())
        }

        if (!conPrivados) exigir("privado = 0")
        exigirAlguno("tipo_id", tipos)
        exigirAlguno("especialidad_id", especialidades)
        exigirAlguno("parte_cuerpo", partesCuerpo)
        // Las fechas se guardan en texto ISO, que se ordena igual que la fecha.
        desde?.let { exigir("fecha_documento >= ?", it.toString()) }
        hasta?.let { exigir("fecha_documento <= ?", it.toString()) }
        palabras.forEach { palabra ->
            // Entre comillas: así palabras como "near" no son operadores de FTS.
            exigir(
                "(rowid IN (SELECT docid FROM documentos_fts WHERE documentos_fts MATCH ?) " +
                    "OR tipo_id IN (${palabra.tipos.marcas()}))",
                "\"${palabra.texto}*\"",
                *palabra.tipos.map { it.toString() }.toTypedArray(),
            )
        }
        return SimpleSQLiteQuery(
            "SELECT id, tipo_id, titulo, fecha_documento, privado, mime, estado_proceso FROM documentos " +
                "WHERE ${condiciones.joinToString(" AND ")} ORDER BY fecha_documento DESC, id DESC",
            argumentos.toTypedArray(),
        )
    }

    private fun Collection<Any>.marcas() = joinToString(",") { "?" }
}
