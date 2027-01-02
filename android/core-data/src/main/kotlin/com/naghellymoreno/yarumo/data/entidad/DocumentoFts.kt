package com.naghellymoreno.yarumo.data.entidad

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions

/**
 * Índice de búsqueda de `documentos` (RF-05). Vive en la misma base cifrada, no guarda otra copia de
 * los textos y no se sincroniza: Room lo mantiene al día con triggers.
 *
 * Se une por `rowid`. VACUUM puede renumerarlo en `documentos`, porque su clave es un UUID: quien
 * agregue un VACUUM debe reconstruir después este índice, como hace [com.naghellymoreno.yarumo.data.base.MIGRACION_2_3].
 */
@Fts4(contentEntity = DocumentoEntidad::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "documentos_fts")
data class DocumentoFts(
    val titulo: String,
    @ColumnInfo(name = "texto_extraido") val textoExtraido: String?,
)
