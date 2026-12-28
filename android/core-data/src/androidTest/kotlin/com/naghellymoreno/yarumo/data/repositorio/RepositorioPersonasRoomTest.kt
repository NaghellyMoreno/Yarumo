package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RepositorioPersonasRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy {
        RepositorioPersonasRoom(base.grupoFamiliarDao(), base.personaDao(), base.accesoDao(), escritura)
    }

    @Test
    fun guardaYActualizaGrupoConSuOutbox() = runTest {
        val original = ModelosFicticios.grupo
        val cambiado = original.copy(nombre = "Otra familia")
        comprobarCreacionYCambio(
            tabla = "grupos_familiares",
            id = original.id.valor,
            sync = { base.grupoFamiliarDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardarGrupo(original)
                assertEquals(original, repositorio.observarGrupo(original.id).first())
            },
            cambiar = { repositorio.guardarGrupo(cambiado) },
        )
        assertEquals(cambiado, repositorio.observarGrupo(original.id).first())
    }

    @Test
    fun guardaYActualizaPersonaConSuOutbox() = runTest {
        val original = ModelosFicticios.persona
        val cambiado = original.copy(nombres = "Carmen")
        comprobarCreacionYCambio(
            tabla = "personas",
            id = original.id.valor,
            sync = { base.personaDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(original)
                assertEquals(original, repositorio.observar(original.id).first())
            },
            cambiar = { repositorio.guardar(cambiado) },
        )
        assertEquals(cambiado, repositorio.observar(original.id).first())
    }

    @Test
    fun guardarPacienteGuardaLaPersonaYSuAcceso() = runTest {
        repositorio.guardarPaciente(ModelosFicticios.persona, ModelosFicticios.acceso)

        assertEquals(
            listOf(ModelosFicticios.persona),
            repositorio.observarDelGrupo(ModelosFicticios.grupo.id).first(),
        )
        assertEquals(1, base.accesoDao().observarDelPaciente(ModelosFicticios.persona.id.valor).first().size)
        assertEquals(listOf("personas", "accesos"), outbox().map { it.tabla })
    }

    @Test
    fun guardarNoReviveUnaPersonaEliminada() = runTest {
        val persona = ModelosFicticios.persona
        repositorio.guardar(persona)
        base.personaDao().eliminar(persona.id.valor, DESPUES)

        assertThrows(IllegalStateException::class.java) { runBlocking { repositorio.guardar(persona) } }
        assertEquals(null, repositorio.observar(persona.id).first())
        assertEquals(1, outbox().size)
    }
}
