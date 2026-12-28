package com.naghellymoreno.yarumo.data.cifrado

import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.KeyStore
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AlmacenClaveBaseTest {
    private val carpeta = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "prueba-clave")
    private val archivoClave = File(carpeta, "prueba.clave")
    private val archivoBase = File(carpeta, "prueba.db")

    private fun almacen() = AlmacenClaveBase(archivoClave, archivoBase, CifradorKeystore(ALIAS))

    private fun borrarLlave() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS)

    @Before
    fun preparar() {
        limpiar()
        carpeta.mkdirs()
    }

    @After
    fun limpiar() {
        carpeta.deleteRecursively()
        borrarLlave()
    }

    @Test
    fun generaUnaClaveDe32BytesYLaRecuperaIgual() {
        val clave = almacen().obtener()

        assertEquals(32, clave.size)
        assertArrayEquals(clave, almacen().obtener())
        assertEquals(listOf(archivoClave), carpeta.listFiles()?.toList())
    }

    @Test
    fun cadaInstalacionTieneUnaClaveDistinta() {
        val primera = almacen().obtener()
        limpiar()
        carpeta.mkdirs()

        assertFalse(primera.contentEquals(almacen().obtener()))
    }

    @Test
    fun elArchivoNoContieneLaClaveEnClaro() {
        val clave = almacen().obtener().toHexString()

        assertFalse(clave in archivoClave.readBytes().toHexString())
    }

    @Test
    fun noCreaOtraClaveSiYaExisteLaBase() {
        archivoBase.writeText("base existente")

        assertThrows(ClaveBaseNoDisponible::class.java) { almacen().obtener() }
        assertFalse(archivoClave.exists())
        assertEquals("base existente", archivoBase.readText())
    }

    @Test
    fun fallaSinReemplazarNadaSiElArchivoEstaAlterado() {
        almacen().obtener()
        val alterado = archivoClave.readBytes().also { it[it.lastIndex] = (it.last() + 1).toByte() }
        archivoClave.writeBytes(alterado)

        assertThrows(ClaveBaseNoDisponible::class.java) { almacen().obtener() }
        assertArrayEquals(alterado, archivoClave.readBytes())
    }

    @Test
    fun fallaSiSePerdioLaLlaveDelKeystore() {
        almacen().obtener()
        borrarLlave()

        assertThrows(ClaveBaseNoDisponible::class.java) { almacen().obtener() }
        assertTrue(archivoClave.exists())
    }

    private companion object {
        const val ALIAS = "prueba_clave_base"
    }
}
