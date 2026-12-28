package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.data.entidad.OutboxEntidad
import com.naghellymoreno.yarumo.data.soporte.BaseEnMemoria
import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.id
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OutboxDaoTest {
    @get:Rule
    val enMemoria = BaseEnMemoria()

    private val dao get() = enMemoria.base.outboxDao()

    @Test
    fun entregaLosCambiosEnOrdenDeEscrituraYPorLotes() = runTest {
        val cambios = (1L..3L).map {
            OutboxEntidad(
                tabla = "personas",
                registroId = id(100 - it),
                operacion = OperacionOutbox.ACTUALIZAR,
                cargaJson = """{"nombres":"Ana"}""",
                creadoEn = CREACION,
            )
        }
        val guardados = cambios.map { it.copy(id = dao.agregar(it)) }

        assertEquals(guardados, dao.obtenerLote(10))
        assertEquals(guardados.take(2), dao.obtenerLote(2))
    }
}
