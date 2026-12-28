package com.naghellymoreno.yarumo.data.cifrado

import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.data.base.SemillaCatalogos
import com.naghellymoreno.yarumo.data.base.YarumoDatabase
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.grupo
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CifradoBaseTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val carpeta = File(contexto.cacheDir, "prueba-cifrado")
    private val archivo = File(carpeta, "prueba.db")
    private val clave = ByteArray(32) { it.toByte() }

    @Before
    fun preparar() {
        limpiar()
        carpeta.mkdirs()
        assertEquals("Familia Ficticia", abrirYLeer(clave, insertar = true))
    }

    @After
    fun limpiar() {
        carpeta.deleteRecursively()
    }

    private fun abrirYLeer(clave: ByteArray, insertar: Boolean = false): String? {
        val base = Room.databaseBuilder(contexto, YarumoDatabase::class.java, archivo.path)
            .openHelperFactory(FabricaBaseCifrada { clave.copyOf() })
            .addCallback(SemillaCatalogos)
            .build()
        return try {
            runBlocking {
                if (insertar) base.grupoFamiliarDao().insertar(grupo())
                base.grupoFamiliarDao().observar(GRUPO).first()?.nombre
            }
        } finally {
            base.close()
        }
    }

    @Test
    fun ningunArchivoDeLaBaseMuestraSuContenido() {
        assertFalse(archivo.readBytes().decodeToString(0, 15) == "SQLite format 3")
        carpeta.listFiles()!!.forEach {
            val contenido = it.readBytes().toString(Charsets.ISO_8859_1)
            assertFalse(it.name, "SQLite format 3" in contenido)
            assertFalse(it.name, "Familia Ficticia" in contenido)
            assertFalse(it.name, "grupos_familiares" in contenido)
        }
    }

    @Test
    fun seVuelveAAbrirConLaMismaClave() {
        assertEquals("Familia Ficticia", abrirYLeer(clave))
    }

    @Test
    fun conOtraClaveOSinClaveNoAbreYNoBorraLaBase() {
        val original = archivo.readBytes()

        assertThrows(SQLiteException::class.java) { abrirYLeer(ByteArray(32) { 9 }) }
        assertThrows(SQLiteException::class.java) { abrirSinCifrado() }

        assertArrayEquals(original, archivo.readBytes())
        assertEquals("Familia Ficticia", abrirYLeer(clave))
    }

    /** Con el SQLite de Android. El manejador vacío evita que Android borre el archivo. */
    private fun abrirSinCifrado() {
        SQLiteDatabase.openDatabase(
            archivo.path,
            null,
            SQLiteDatabase.OPEN_READONLY,
            DatabaseErrorHandler { },
        ).use { db ->
            db.rawQuery("SELECT count(*) FROM sqlite_master", null).use { it.moveToFirst() }
        }
    }

    /** El manejador de errores habitual de Android borraría el archivo. SQLCipher no debe hacerlo. */
    @Test
    fun unaBaseDanadaNoSeBorra() {
        val danada = archivo.readBytes().also { bytes -> for (i in 100 until 2000) bytes[i] = 0 }
        archivo.writeBytes(danada)

        assertThrows(SQLiteException::class.java) { abrirYLeer(clave) }
        assertTrue(archivo.exists())
        assertArrayEquals(danada, archivo.readBytes())
    }
}
