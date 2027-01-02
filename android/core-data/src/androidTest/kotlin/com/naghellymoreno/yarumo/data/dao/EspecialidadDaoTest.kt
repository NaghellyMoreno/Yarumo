package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.EspecialidadEntidad
import com.naghellymoreno.yarumo.data.soporte.CARDIOLOGIA
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.OTRO_GRUPO
import com.naghellymoreno.yarumo.data.soporte.ajuste
import com.naghellymoreno.yarumo.data.soporte.especialidad
import com.naghellymoreno.yarumo.data.soporte.id
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EspecialidadDaoTest : PruebaDeDao<EspecialidadEntidad>() {
    override val dao get() = base.especialidadDao()
    override val fila = especialidad(ID)
    override val modificada = fila.copy(nombre = "Otra ficticia", activa = false)

    override fun visibles(): Flow<List<EspecialidadEntidad>> = dao.observar(ID).map(::listOfNotNull)
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun EspecialidadEntidad.columnasSync() = sync

    private suspend fun delGrupo(grupoId: UUID = GRUPO) = dao.observarDelGrupo(grupoId).first()

    @Test
    fun listaPorOrdenYLuegoPorNombre() = runTest {
        dao.insertar(especialidad(ID, orden = 0))
        dao.insertar(especialidad(id(1001), orden = 0, nombre = "Alergología ficticia"))

        assertEquals(listOf(id(1001), ID), delGrupo().take(2).map { it.id })
    }

    @Test
    fun cadaGrupoVeLasGlobalesYSoloLasSuyas() = runTest {
        dao.insertar(especialidad(ID))

        assertTrue(delGrupo().any { it.id == ID && it.grupoId == GRUPO })
        assertEquals(9, delGrupo(OTRO_GRUPO).size)
        dao.eliminar(ID, DESPUES)
        assertEquals(9, delGrupo().size)
    }

    @Test
    fun elAjusteSoloCambiaLoQueVeSuGrupo() = runTest {
        val original = delGrupo().single { it.id == CARDIOLOGIA }
        base.ajusteEspecialidadDao().insertar(ajuste(ID, nombreVisible = "Corazón", orden = 1, activa = false))

        assertEquals(
            original.copy(nombre = "Corazón", orden = 1, activa = false),
            delGrupo().single { it.id == CARDIOLOGIA },
        )
        assertEquals(original, delGrupo(OTRO_GRUPO).single { it.id == CARDIOLOGIA })
        assertEquals("Cardiología", dao.observar(CARDIOLOGIA).first()?.nombre)
    }

    @Test
    fun loNuloDelAjusteConservaElValorGlobal() = runTest {
        base.ajusteEspecialidadDao().insertar(ajuste(ID, activa = false))

        val ajustada = delGrupo().single { it.id == CARDIOLOGIA }
        assertEquals("Cardiología" to 4, ajustada.nombre to ajustada.orden)
        assertFalse(ajustada.activa)
    }

    @Test
    fun observaUnaPorId() = runTest {
        assertEquals("Cardiología", dao.observar(CARDIOLOGIA).first()?.nombre)
        assertEquals(null, dao.observar(ID).first())
    }
}
