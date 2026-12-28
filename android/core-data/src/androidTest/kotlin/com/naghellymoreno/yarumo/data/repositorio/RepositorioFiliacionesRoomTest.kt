package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.data.soporte.sync
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioFiliacionesRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioFiliacionesRoom(base.filiacionDao(), base.parejaDao(), escritura) }

    @Test
    fun guardaYActualizaFiliacionConSuOutbox() = runTest {
        val original = ModelosFicticios.filiacion
        val cambiado = original.copy(tipo = TipoFiliacion.BIOLOGICA)
        base.personaDao().insertar(ModelosFicticios.persona.aEntidad(sync()))
        base.personaDao().insertar(ModelosFicticios.otraPersona.aEntidad(sync()))
        comprobarCreacionYCambio(
            tabla = "filiaciones",
            id = original.id.valor,
            sync = { base.filiacionDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(original)
                assertEquals(listOf(original), repositorio.observarDelGrupo(ModelosFicticios.grupo.id).first())
            },
            cambiar = { repositorio.guardar(cambiado) },
        )
        assertEquals(listOf(cambiado), repositorio.observarDelGrupo(ModelosFicticios.grupo.id).first())
    }

    @Test
    fun guardaYActualizaParejaConSuOutbox() = runTest {
        val original = ModelosFicticios.pareja
        val cambiado = original.copy(hasta = null)
        base.personaDao().insertar(ModelosFicticios.persona.aEntidad(sync()))
        base.personaDao().insertar(ModelosFicticios.otraPersona.aEntidad(sync()))
        comprobarCreacionYCambio(
            tabla = "parejas",
            id = original.id.valor,
            sync = { base.parejaDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardarPareja(original)
                assertEquals(listOf(original), repositorio.observarParejasDelGrupo(ModelosFicticios.grupo.id).first())
            },
            cambiar = { repositorio.guardarPareja(cambiado) },
        )
        assertEquals(listOf(cambiado), repositorio.observarParejasDelGrupo(ModelosFicticios.grupo.id).first())
    }
}
