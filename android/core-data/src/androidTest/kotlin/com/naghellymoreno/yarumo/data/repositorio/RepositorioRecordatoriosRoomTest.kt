package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.modelo.RecordatoriosActivos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioRecordatoriosRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioRecordatoriosRoom(base.recordatorioDao()) }
    private val pendiente = ModelosFicticios.pendiente.copy(estado = EstadoPendiente.PENDIENTE, todoElDia = true)

    @Test
    fun guardaCadaCombinacionSinPasarPorLaOutbox() = runTest {
        val combinaciones = listOf(emptySet(), Antelacion.entries.toSet()) + Antelacion.entries.map { setOf(it) }
        combinaciones.forEach {
            val recordatorios = Recordatorios(pendiente.id, it, CREACION)
            repositorio.guardar(recordatorios)
            assertEquals(recordatorios, repositorio.observar(pendiente.id).first())
        }
        assertEquals(0, outbox().size)
    }

    @Test
    fun losActivosTraenLaFechaDelPendiente() = runTest {
        RepositorioPendientesRoom(base.pendienteDao(), escritura).guardar(pendiente)
        repositorio.guardar(Recordatorios(pendiente.id, setOf(Antelacion.UN_DIA_ANTES), CREACION))
        repositorio.marcarAtendidos(pendiente.id, DESPUES)
        assertEquals(
            listOf(
                RecordatoriosActivos(
                    Recordatorios(pendiente.id, setOf(Antelacion.UN_DIA_ANTES), DESPUES),
                    checkNotNull(pendiente.fechaHora),
                    todoElDia = true,
                ),
            ),
            repositorio.obtenerActivos(),
        )
    }
}
