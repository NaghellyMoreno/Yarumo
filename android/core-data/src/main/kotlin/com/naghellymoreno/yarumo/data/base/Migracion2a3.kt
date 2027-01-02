package com.naghellymoreno.yarumo.data.base

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** T-17 · Índice de búsqueda de los documentos y eventos de auditoría por enviar. */
internal val MIGRACION_2_3 = object : Migration(2, 3) {
    /** Room la ejecuta en una transacción. Después crea los triggers que mantienen el índice al día. */
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS `documentos_fts` USING FTS4(" +
                "`titulo` TEXT NOT NULL, `texto_extraido` TEXT, tokenize=unicode61, content=`documentos`)",
        )
        // Indexa los documentos que ya existen.
        db.execSQL("INSERT INTO documentos_fts(documentos_fts) VALUES ('rebuild')")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `auditoria_por_enviar` (
                `id` TEXT NOT NULL, `usuario_id` TEXT NOT NULL, `accion` TEXT NOT NULL,
                `entidad` TEXT NOT NULL, `entidad_id` TEXT NOT NULL, `en` INTEGER NOT NULL, PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}
