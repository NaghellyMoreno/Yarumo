package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioAccesosRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioAccesosRoom(base.accesoDao(), escritura) }

    @Test
    fun guardaYActualizaAccesoConSuOutbox() = runTest {
        val original = ModelosFicticios.acceso
        val cambiado = original.copy(estado = EstadoAcceso.REVOCADO)
        comprobarCreacionYCambio(
            tabla = "accesos",
            id = original.id.valor,
            sync = { base.accesoDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(original)
                assertEquals(listOf(original), repositorio.observarDelPaciente(original.pacienteId).first())
            },
            cambiar = { repositorio.guardar(cambiado) },
        )
        assertEquals(listOf(cambiado), repositorio.observarDelPaciente(original.pacienteId).first())
    }

    @Test
    fun observaLosDelUsuario() = runTest {
        repositorio.guardar(ModelosFicticios.acceso)

        assertEquals(
            listOf(ModelosFicticios.acceso),
            repositorio.observarDelUsuario(ModelosFicticios.acceso.usuarioId).first(),
        )
    }
}
