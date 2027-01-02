package com.naghellymoreno.yarumo.data.base

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** T-18 · Pendientes de todo el día (ADR 0011) y recordatorios de este celular. */
internal val MIGRACION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `pendientes` ADD COLUMN `todo_el_dia` INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `recordatorios` (
                `pendiente_id` TEXT NOT NULL, `un_dia_antes` INTEGER NOT NULL, `dos_horas_antes` INTEGER NOT NULL,
                `a_la_hora` INTEGER NOT NULL, `atendido_hasta` INTEGER NOT NULL, PRIMARY KEY(`pendiente_id`)
            )
            """.trimIndent(),
        )
    }
}
