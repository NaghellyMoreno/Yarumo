package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.CursorSyncEntidad
import com.naghellymoreno.yarumo.data.soporte.BaseEnMemoria
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CursorSyncDaoTest {
    @get:Rule
    val enMemoria = BaseEnMemoria()

    private val dao get() = enMemoria.base.cursorSyncDao()

    @Test
    fun guardaUnCursorPorTablaYLoReemplaza() = runTest {
        assertEquals(null, dao.obtenerUltimoSeq("personas"))

        dao.guardar(CursorSyncEntidad("personas", 5))
        dao.guardar(CursorSyncEntidad("documentos", 7))
        dao.guardar(CursorSyncEntidad("personas", 9))

        assertEquals(9L, dao.obtenerUltimoSeq("personas"))
        assertEquals(7L, dao.obtenerUltimoSeq("documentos"))
    }
}
