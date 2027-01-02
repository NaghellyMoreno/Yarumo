package com.naghellymoreno.yarumo.data.base

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** T-16 · Especialidades propias de cada grupo y ajustes sobre las globales (ADR 0010). */
internal val MIGRACION_1_2 = object : Migration(1, 2) {
    /** Room la ejecuta en una transacción: si algo falla, la base queda en la versión 1. */
    override fun migrate(db: SupportSQLiteDatabase) {
        // Las filas que ya existen son las globales: quedan con grupo_id nulo.
        db.execSQL("ALTER TABLE `especialidades` ADD COLUMN `grupo_id` TEXT")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ajustes_especialidad` (
                `id` TEXT NOT NULL, `grupo_id` TEXT NOT NULL, `especialidad_id` TEXT NOT NULL,
                `nombre_visible` TEXT, `orden` INTEGER, `activa` INTEGER NOT NULL,
                `creado_en` INTEGER NOT NULL, `actualizado_en` INTEGER NOT NULL, `eliminado_en` INTEGER,
                `version` INTEGER NOT NULL, `seq_servidor` INTEGER, PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_ajustes_especialidad_grupo_id_especialidad_id` " +
                "ON `ajustes_especialidad` (`grupo_id`, `especialidad_id`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_ajustes_especialidad_eliminado_en` " +
                "ON `ajustes_especialidad` (`eliminado_en`)",
        )
    }
}
