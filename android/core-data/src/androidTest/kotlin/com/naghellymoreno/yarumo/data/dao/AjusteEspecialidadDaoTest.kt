package com.naghellymoreno.yarumo.data.dao

import android.database.sqlite.SQLiteConstraintException
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.NEUROLOGIA
import com.naghellymoreno.yarumo.data.soporte.OTRO_GRUPO
import com.naghellymoreno.yarumo.data.soporte.ajuste
import com.naghellymoreno.yarumo.data.soporte.id
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AjusteEspecialidadDaoTest : PruebaDeDao<AjusteEspecialidadEntidad>() {
    override val dao get() = base.ajusteEspecialidadDao()
    override val fila = ajuste(ID, nombreVisible = "Corazón", orden = 2)
    override val modificada = fila.copy(nombreVisible = null, orden = null, activa = false)

    override fun visibles(): Flow<List<AjusteEspecialidadEntidad>> = dao.observarDelGrupo(GRUPO)
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun AjusteEspecialidadEntidad.columnasSync() = sync

    @Test
    fun soloEntregaLosDelGrupo() = runTest {
        dao.insertar(fila)
        dao.insertar(ajuste(id(1001), grupoId = OTRO_GRUPO))

        assertEquals(listOf(fila), dao.observarDelGrupo(GRUPO).first())
    }

    @Test
    fun hayUnSoloAjustePorGrupoYEspecialidad() = runTest {
        dao.insertar(fila)
        dao.insertar(ajuste(id(1001), especialidadId = NEUROLOGIA))

        assertThrows(SQLiteConstraintException::class.java) { runBlocking { dao.insertar(ajuste(id(1002))) } }
    }
}
