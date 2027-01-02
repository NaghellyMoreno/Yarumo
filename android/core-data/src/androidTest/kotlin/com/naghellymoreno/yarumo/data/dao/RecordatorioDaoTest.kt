package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.RecordatorioEntidad
import com.naghellymoreno.yarumo.data.soporte.BaseEnMemoria
import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.data.soporte.pendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class RecordatorioDaoTest {
    @get:Rule
    val enMemoria = BaseEnMemoria()

    private val dao get() = enMemoria.base.recordatorioDao()
    private val pendientes get() = enMemoria.base.pendienteDao()

    private fun recordatorio(id: UUID) = RecordatorioEntidad(id, true, false, true, CREACION)

    @Test
    fun guardaReemplazaYObserva() = runTest {
        assertNull(dao.observar(id(1)).first())
        dao.guardar(recordatorio(id(1)))
        val cambiado = RecordatorioEntidad(id(1), false, true, false, DESPUES)
        dao.guardar(cambiado)
        assertEquals(cambiado, dao.observar(id(1)).first())
    }

    @Test
    fun activosOmiteLosQueNoPuedenAvisar() = runTest {
        pendientes.insertar(pendiente(id(1)).copy(todoElDia = true))
        pendientes.insertar(pendiente(id(2), fechaHora = null))
        pendientes.insertar(pendiente(id(3)).copy(estado = EstadoPendiente.REALIZADO))
        pendientes.insertar(pendiente(id(4)).copy(estado = EstadoPendiente.CANCELADO))
        pendientes.insertar(pendiente(id(5)))
        pendientes.eliminar(id(5), DESPUES)
        pendientes.insertar(pendiente(id(6)))
        (1L..5L).forEach { dao.guardar(recordatorio(id(it))) }
        dao.guardar(RecordatorioEntidad(id(6), false, false, false, CREACION))
        // Sin su pendiente en este celular.
        dao.guardar(recordatorio(id(7)))

        assertEquals(listOf(RecordatorioActivoFila(recordatorio(id(1)), DESPUES, true)), dao.obtenerActivos())
    }

    @Test
    fun marcarAtendidosSoloCambiaEsePendiente() = runTest {
        dao.guardar(recordatorio(id(1)))
        dao.guardar(recordatorio(id(2)))
        dao.marcarAtendidos(id(1), DESPUES)
        assertEquals(DESPUES, dao.observar(id(1)).first()?.atendidoHasta)
        assertEquals(CREACION, dao.observar(id(2)).first()?.atendidoHasta)
    }
}
