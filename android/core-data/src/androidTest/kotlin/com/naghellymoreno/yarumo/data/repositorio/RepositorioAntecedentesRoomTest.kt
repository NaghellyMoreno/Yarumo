package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.mapeador.aEntidad
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.data.soporte.sync
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioAntecedentesRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioAntecedentesRoom(base.antecedenteDao(), escritura) }

    @Test
    fun guardaYActualizaAntecedenteConSuOutbox() = runTest {
        val original = ModelosFicticios.antecedente
        val cambiado = original.copy(condicion = "Otra")
        comprobarCreacionYCambio(
            tabla = "antecedentes",
            id = original.id.valor,
            sync = { base.antecedenteDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(original)
                assertEquals(listOf(original), repositorio.observarDePersona(original.personaId).first())
            },
            cambiar = { repositorio.guardar(cambiado) },
        )
        assertEquals(listOf(cambiado), repositorio.observarDePersona(original.personaId).first())
    }

    @Test
    fun observaLosDelGrupoPorEspecialidad() = runTest {
        val antecedente = ModelosFicticios.antecedente
        base.personaDao().insertar(ModelosFicticios.persona.aEntidad(sync()))
        repositorio.guardar(antecedente)

        assertEquals(
            listOf(antecedente),
            repositorio.observarDelGrupoPorEspecialidad(ModelosFicticios.grupo.id, antecedente.especialidadId).first(),
        )
    }
}
