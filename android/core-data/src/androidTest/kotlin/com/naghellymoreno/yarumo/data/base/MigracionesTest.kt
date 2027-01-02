package com.naghellymoreno.yarumo.data.base

import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.data.dao.ConsultaDocumentos
import com.naghellymoreno.yarumo.data.dao.PalabraBuscada
import com.naghellymoreno.yarumo.data.soporte.CARDIOLOGIA
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.LABORATORIO
import com.naghellymoreno.yarumo.data.soporte.documento
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test

/** Toda versión nueva agrega aquí una prueba con runMigrationsAndValidate. */
class MigracionesTest {
    private val instrumentacion = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val ayudante = MigrationTestHelper(instrumentacion, YarumoDatabase::class.java)

    @After
    fun borrarBaseDePrueba() {
        instrumentacion.targetContext.deleteDatabase(NOMBRE)
    }

    /** Una base como las que ya existen: con el catálogo, un grupo y un documento por enviar. */
    private fun crearVersion1() = ayudante.createDatabase(NOMBRE, 1).use { db ->
        SemillaCatalogos.onCreate(db)
        db.execSQL(
            """
            INSERT INTO grupos_familiares (id, nombre, creado_en, actualizado_en, version)
            VALUES (?, 'Familia Ficticia', 0, 0, 1)
            """.trimIndent(),
            arrayOf<Any>(GRUPO.toString()),
        )
        db.execSQL(
            """
            INSERT INTO documentos (id, paciente_id, especialidad_id, tipo_id, titulo, ruta_archivo, mime,
                tamano_bytes, sha256, privado, estado_proceso, creado_por, creado_en, actualizado_en, version)
            VALUES (?, ?, ?, ?, 'Documento ficticio', 'documentos/ficticio', 'application/pdf',
                10, 'sha-ficticio', 0, 'guardado_local', ?, 0, 0, 1)
            """.trimIndent(),
            arrayOf<Any>(
                DOCUMENTO.toString(), id(10).toString(), CARDIOLOGIA.toString(), LABORATORIO.toString(),
                id(11).toString(),
            ),
        )
        db.execSQL(
            "INSERT INTO outbox (tabla, registro_id, operacion, carga_json, creado_en, intentos) " +
                "VALUES ('documentos', ?, 'insertar', '{}', 0, 0)",
            arrayOf<Any>(DOCUMENTO.toString()),
        )
    }

    private fun abrir(vararg migraciones: Migration) =
        Room.databaseBuilder(instrumentacion.targetContext, YarumoDatabase::class.java, NOMBRE)
            .addMigrations(*migraciones)
            .build()

    /** Room compara el esquema que deja la migración con el exportado. */
    @Test
    fun de1a2DejaElEsquemaEsperadoYLasGlobalesSinGrupo() {
        crearVersion1()
        ayudante.runMigrationsAndValidate(NOMBRE, 2, true, MIGRACION_1_2).use { db ->
            db.query("SELECT COUNT(*) FROM especialidades WHERE grupo_id IS NULL").use {
                it.moveToFirst()
                assertEquals(ESPECIALIDADES_INICIALES.size, it.getInt(0))
            }
        }
    }

    @Test
    fun de2a3DejaElEsquemaEsperadoEIndexaLoQueYaExiste() {
        crearVersion1()
        ayudante.runMigrationsAndValidate(NOMBRE, 2, true, MIGRACION_1_2).close()
        ayudante.runMigrationsAndValidate(NOMBRE, 3, true, MIGRACION_2_3).use(::comprobarIndiceYAuditoria)
    }

    @Test
    fun de1a4DejaElEsquemaEsperadoEIndexaLoQueYaExiste() {
        crearVersion1()
        ayudante.runMigrationsAndValidate(NOMBRE, 4, true, *YarumoDatabase.MIGRACIONES)
            .use(::comprobarIndiceYAuditoria)
    }

    @Test
    fun de3a4ConservaLosPendientesYLosDejaConHora() {
        crearVersion1()
        ayudante.runMigrationsAndValidate(NOMBRE, 3, true, MIGRACION_1_2, MIGRACION_2_3).use { db ->
            db.execSQL(
                """
                INSERT INTO pendientes (id, paciente_id, especialidad_id, tipo, titulo, fecha_hora, estado,
                    creado_en, actualizado_en, version)
                VALUES (?, ?, ?, 'cita', 'Cita ficticia', 1000, 'pendiente', 0, 0, 1)
                """.trimIndent(),
                arrayOf<Any>(id(70).toString(), id(10).toString(), CARDIOLOGIA.toString()),
            )
        }
        ayudante.runMigrationsAndValidate(NOMBRE, 4, true, MIGRACION_3_4).use { db ->
            db.query("SELECT titulo, fecha_hora, todo_el_dia FROM pendientes").use {
                assertEquals(1, it.count)
                it.moveToFirst()
                assertEquals(listOf("Cita ficticia", "1000", "0"), (0..2).map(it::getString))
            }
            db.query("SELECT COUNT(*) FROM recordatorios").use {
                it.moveToFirst()
                assertEquals(0, it.getInt(0))
            }
        }
    }

    private fun comprobarIndiceYAuditoria(db: SupportSQLiteDatabase) {
        db.query(
            "SELECT d.id FROM documentos d JOIN documentos_fts f ON f.docid = d.rowid " +
                "WHERE documentos_fts MATCH 'ficti*'",
        ).use {
            assertEquals(1, it.count)
            it.moveToFirst()
            assertEquals(DOCUMENTO.toString(), it.getString(0))
        }
        db.query("SELECT COUNT(*) FROM auditoria_por_enviar").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
    }

    /** Los triggers los crea Room al abrir, no la migración. */
    @Test
    fun trasMigrarElIndiceSigueLosCambios() = runTest {
        crearVersion1()
        val base = abrir(*YarumoDatabase.MIGRACIONES)
        try {
            val dao = base.documentoDao()
            dao.insertar(documento(id(61), pacienteId = id(10)).copy(titulo = "Agregado despues"))
            dao.actualizar(dao.obtenerConEliminadas(DOCUMENTO)!!.copy(titulo = "Renombrado"))
            suspend fun buscar(palabra: String) = dao.buscar(
                ConsultaDocumentos(id(10), conPrivados = true, palabras = listOf(PalabraBuscada(palabra, emptyList()))),
            ).first().map { it.id }

            assertEquals(listOf(id(61)), buscar("agregado"))
            assertEquals(listOf(DOCUMENTO), buscar("renombrado"))
            assertEquals(emptyList<UUID>(), buscar("ficticio"))
        } finally {
            base.close()
        }
    }

    @Test
    fun laVersionActualAbreUnaBaseVersion1SinPerderDatos() = runTest {
        crearVersion1()
        val base = abrir(*YarumoDatabase.MIGRACIONES)
        try {
            assertEquals("Familia Ficticia", base.grupoFamiliarDao().observar(GRUPO).first()?.nombre)
            assertEquals("Documento ficticio", base.documentoDao().observar(DOCUMENTO).first()?.titulo)
            assertEquals(1, base.outboxDao().obtenerLote(10).size)
            assertEquals(
                ESPECIALIDADES_INICIALES.map { it.nombre },
                base.especialidadDao().observarDelGrupo(GRUPO).first().map { it.nombre },
            )
        } finally {
            base.close()
        }
    }

    /** Con fallbackToDestructiveMigration no fallaría: abriría una base vacía. */
    @Test
    fun siFaltaLaMigracionFallaYConservaLosDatos() {
        crearVersion1()
        comprobarQueFallaYConserva { abrir() }
    }

    @Test
    fun siLaMigracionFallaAMitadConservaLosDatosYLaVersion() {
        crearVersion1()
        comprobarQueFallaYConserva {
            abrir(
                object : Migration(1, 2) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("DELETE FROM documentos")
                        error("fallo provocado")
                    }
                },
            )
        }
    }

    private fun comprobarQueFallaYConserva(construir: () -> YarumoDatabase) {
        val base = construir()
        try {
            assertThrows(IllegalStateException::class.java) { base.openHelper.writableDatabase }
        } finally {
            base.close()
        }
        val ruta = instrumentacion.targetContext.getDatabasePath(NOMBRE).path
        SQLiteDatabase.openDatabase(ruta, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            assertEquals(1, db.version)
            assertEquals(1, DatabaseUtils.queryNumEntries(db, "documentos"))
            assertEquals(1, DatabaseUtils.queryNumEntries(db, "outbox"))
        }
    }

    private companion object {
        const val NOMBRE = "prueba-migraciones.db"
        val DOCUMENTO = id(60)
    }
}
