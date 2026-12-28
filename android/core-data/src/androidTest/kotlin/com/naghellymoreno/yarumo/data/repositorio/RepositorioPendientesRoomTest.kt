package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.data.soporte.sync
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioPendientesRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioPendientesRoom(base.pendienteDao(), escritura) }

    @Test
    fun guardaYActualizaPendienteConSuOutbox() = runTest {
        val original = ModelosFicticios.pendiente
        val cambiado = original.copy(estado = EstadoPendiente.CANCELADO)
        comprobarCreacionYCambio(
            tabla = "pendientes",
            id = original.id.valor,
            sync = { base.pendienteDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(original)
                assertEquals(listOf(original), repositorio.observarDelPaciente(original.pacienteId).first())
            },
            cambiar = { repositorio.guardar(cambiado) },
        )
        assertEquals(listOf(cambiado), repositorio.observarDelPaciente(original.pacienteId).first())
    }

    @Test
    fun guardarConservaLaExtraccionYElNumeroDelServidor() = runTest {
        val pendiente = ModelosFicticios.pendiente
        val bajado = pendiente.aEntidad(sync().copy(seqServidor = 7), extraccionId = UUID(0, 5))
        base.pendienteDao().insertar(bajado)

        repositorio.guardar(pendiente.copy(titulo = "Otro título"))

        val fila = base.pendienteDao().obtenerConEliminadas(pendiente.id.valor)
        assertEquals(UUID(0, 5), fila?.extraccionId)
        assertEquals(7L, fila?.sync?.seqServidor)
        assertEquals("Otro título", repositorio.observar(pendiente.id).first()?.titulo)
    }
}
