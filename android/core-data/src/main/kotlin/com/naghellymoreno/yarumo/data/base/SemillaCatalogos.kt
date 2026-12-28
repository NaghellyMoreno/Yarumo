package com.naghellymoreno.yarumo.data.base

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import java.time.Instant

/**
 * Llena los catálogos de RF-02 y RF-03 al crear la base.
 *
 * No pasa por la outbox: el servidor tendrá las mismas filas, con los mismos ids.
 */
object SemillaCatalogos : RoomDatabase.Callback() {
    /** Fija, para que la semilla sea idéntica en todos los celulares. */
    private val CREADO_EN = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli()

    /** Android llama a onCreate dentro de una transacción: la semilla queda completa o no queda. */
    override fun onCreate(db: SupportSQLiteDatabase) {
        ESPECIALIDADES_INICIALES.forEach {
            db.execSQL(
                """
                INSERT INTO especialidades (id, nombre, orden, activa, creado_en, actualizado_en, version)
                VALUES (?, ?, ?, ?, ?, ?, 1)
                """.trimIndent(),
                arrayOf<Any>(it.id.valor.toString(), it.nombre, it.orden, it.activa.aEntero(), CREADO_EN, CREADO_EN),
            )
        }
        TIPOS_DOCUMENTO_INICIALES.forEach {
            db.execSQL(
                """
                INSERT INTO tipos_documento (id, nombre, es_imagen_diagnostica, creado_en, actualizado_en, version)
                VALUES (?, ?, ?, ?, ?, 1)
                """.trimIndent(),
                arrayOf<Any>(it.id.valor.toString(), it.nombre, it.esImagenDiagnostica.aEntero(), CREADO_EN, CREADO_EN),
            )
        }
    }

    private fun Boolean.aEntero() = if (this) 1 else 0
}
