package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.AccesoEntidad
import com.naghellymoreno.yarumo.data.soporte.acceso
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.Rol
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AccesoDaoTest : PruebaDeDao<AccesoEntidad>() {
    override val dao get() = base.accesoDao()
    override val fila = acceso(ID)
    override val modificada = fila.copy(rol = Rol.LECTOR, estado = EstadoAcceso.REVOCADO)

    override fun visibles(): Flow<List<AccesoEntidad>> = dao.observarDelPaciente(id(10))
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun AccesoEntidad.columnasSync() = sync

    @Test
    fun filtraPorPacienteYPorUsuario() = runTest {
        dao.insertar(acceso(id(1), pacienteId = id(10), usuarioId = id(90)))
        dao.insertar(acceso(id(2), pacienteId = id(10), usuarioId = id(91)))
        dao.insertar(acceso(id(3), pacienteId = id(11), usuarioId = id(90)))

        assertEquals(listOf(id(1), id(2)), dao.observarDelPaciente(id(10)).first().map { it.id })
        assertEquals(listOf(id(1), id(3)), dao.observarDelUsuario(id(90)).first().map { it.id })
    }
}
