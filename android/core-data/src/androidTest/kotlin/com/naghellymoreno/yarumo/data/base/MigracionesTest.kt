package com.naghellymoreno.yarumo.data.base

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Al crear la versión 2, agrega aquí una prueba con runMigrationsAndValidate. */
class MigracionesTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val ayudante = MigrationTestHelper(instrumentacion, YarumoDatabase::class.java)

    @After
    fun borrarBaseDePrueba() {
        instrumentacion.targetContext.deleteDatabase(NOMBRE)
    }

    /** Room compara el esquema al abrir: falla si las entidades ya no coinciden con lo exportado. */
    @Test
    fun laVersionActualAbreUnaBaseVersion1SinPerderDatos() = runTest {
        ayudante.createDatabase(NOMBRE, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO grupos_familiares (id, nombre, creado_en, actualizado_en, version)
                VALUES (?, 'Familia Ficticia', 0, 0, 1)
                """.trimIndent(),
                arrayOf<Any>(GRUPO.toString()),
            )
        }

        val base = Room.databaseBuilder(instrumentacion.targetContext, YarumoDatabase::class.java, NOMBRE)
            .addMigrations(*YarumoDatabase.MIGRACIONES)
            .build()
        try {
            assertEquals("Familia Ficticia", base.grupoFamiliarDao().observar(GRUPO).first()?.nombre)
        } finally {
            base.close()
        }
    }

    private companion object {
        const val NOMBRE = "prueba-migraciones.db"
    }
}
