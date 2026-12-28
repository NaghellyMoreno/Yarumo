package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.PendienteEntidad
import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.data.soporte.pendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PendienteDaoTest : PruebaDeDao<PendienteEntidad>() {
    override val dao get() = base.pendienteDao()
    override val fila = pendiente(ID)
    override val modificada = fila.copy(
        estado = EstadoPendiente.REALIZADO,
        extraccionId = id(5),
        documentoOrigenId = id(6),
    )

    override fun visibles(): Flow<List<PendienteEntidad>> = dao.observarDelPaciente(id(10))
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun PendienteEntidad.columnasSync() = sync

    @Test
    fun listaSoloLosDelPacienteYDejaAlFinalLosQueNoTienenFecha() = runTest {
        dao.insertar(pendiente(id(1), fechaHora = null))
        dao.insertar(pendiente(id(2), fechaHora = DESPUES))
        dao.insertar(pendiente(id(3), fechaHora = CREACION))
        dao.insertar(pendiente(id(4), pacienteId = id(11)))

        assertEquals(listOf(id(3), id(2), id(1)), dao.observarDelPaciente(id(10)).first().map { it.id })
    }

    @Test
    fun observaUnoPorId() = runTest {
        dao.insertar(fila)
        assertEquals(fila, dao.observar(ID).first())

        dao.eliminar(ID, DESPUES)
        assertEquals(null, dao.observar(ID).first())
    }
}
