package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioEspecialidadesRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioEspecialidadesRoom(base.especialidadDao(), escritura) }

    @Test
    fun guardaYActualizaEspecialidadConSuOutbox() = runTest {
        val original = ModelosFicticios.especialidad
        val cambiado = original.copy(nombre = "Otra", activa = true)
        comprobarCreacionYCambio(
            tabla = "especialidades",
            id = original.id.valor,
            sync = { base.especialidadDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(original)
                assertEquals(original, repositorio.observar(original.id).first())
            },
            cambiar = { repositorio.guardar(cambiado) },
        )
        assertEquals(cambiado, repositorio.observar(original.id).first())
    }

    @Test
    fun entregaElCatalogoInicial() = runTest {
        assertEquals(ESPECIALIDADES_INICIALES, repositorio.observarTodas().first())
    }
}
