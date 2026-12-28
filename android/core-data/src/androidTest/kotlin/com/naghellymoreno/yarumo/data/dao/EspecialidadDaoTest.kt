package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import com.naghellymoreno.yarumo.data.soporte.CARDIOLOGIA
import com.naghellymoreno.yarumo.data.soporte.especialidad
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class EspecialidadDaoTest : PruebaDeDao<EspecialidadEntidad>() {
    override val dao get() = base.especialidadDao()
    override val fila = especialidad(ID)
    override val modificada = fila.copy(nombre = "Otra ficticia", activa = false)

    override fun visibles(): Flow<List<EspecialidadEntidad>> = dao.observarTodas()
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun EspecialidadEntidad.columnasSync() = sync

    @Test
    fun listaPorOrden() = runTest {
        dao.insertar(especialidad(ID, orden = 0))

        assertEquals(ID, dao.observarTodas().first().first().id)
    }

    @Test
    fun observaUnaPorId() = runTest {
        assertEquals("Cardiología", dao.observar(CARDIOLOGIA).first()?.nombre)
        assertEquals(null, dao.observar(ID).first())
    }
}
