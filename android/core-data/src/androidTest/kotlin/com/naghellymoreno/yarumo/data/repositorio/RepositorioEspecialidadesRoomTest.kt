package com.naghellymoreno.yarumo.data.repositorio

import android.database.sqlite.SQLiteException
import com.naghellymoreno.yarumo.data.entidad.AjusteEspecialidadEntidad
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.data.soporte.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositorioEspecialidadesRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy {
        RepositorioEspecialidadesRoom(base.especialidadDao(), base.ajusteEspecialidadDao(), escritura)
    }
    private val grupoId = ModelosFicticios.grupo.id
    private val otroGrupoId = GrupoId(OTRO_GRUPO)
    private val global = ESPECIALIDADES_INICIALES.first()

    private suspend fun catalogo() = repositorio.observarDelGrupo(grupoId).first()

    @Test
    fun guardaYActualizaUnaPropiaConSuOutbox() = runTest {
        val original = ModelosFicticios.especialidad
        val cambiada = original.copy(nombre = "Otra", activa = true)
        comprobarCreacionYCambio(
            tabla = "especialidades",
            id = original.id.valor,
            sync = { base.especialidadDao().obtenerConEliminadas(original.id.valor)?.sync },
            crear = {
                repositorio.guardar(grupoId, listOf(original))
                assertEquals(original, repositorio.observar(original.id).first())
            },
            cambiar = { repositorio.guardar(grupoId, listOf(cambiada)) },
        )
        assertEquals(ESPECIALIDADES_INICIALES + cambiada, catalogo())
    }

    @Test
    fun cambiarUnaGlobalGuardaUnAjusteYNoTocaLaFilaGlobal() = runTest {
        val id = AjusteEspecialidadEntidad.idPara(grupoId.valor, global.id.valor)
        val renombrada = global.copy(nombre = "Interna ficticia")
        comprobarCreacionYCambio(
            tabla = "ajustes_especialidad",
            id = id,
            sync = { base.ajusteEspecialidadDao().obtenerConEliminadas(id)?.sync },
            crear = { repositorio.guardar(grupoId, listOf(renombrada)) },
            cambiar = { repositorio.guardar(grupoId, listOf(renombrada.copy(activa = false))) },
        )
        assertEquals(renombrada.copy(activa = false), catalogo().first())
        assertEquals(global, repositorio.observar(global.id).first())
        assertEquals(ESPECIALIDADES_INICIALES, repositorio.observarDelGrupo(otroGrupoId).first())
        assertEquals(null, base.ajusteEspecialidadDao().obtenerConEliminadas(id)?.orden)
    }

    @Test
    fun volverAlNombreGlobalDejaElAjusteNulo() = runTest {
        repositorio.guardar(grupoId, listOf(global.copy(nombre = "Interna ficticia")))
        repositorio.guardar(grupoId, listOf(global))

        assertEquals(null, base.ajusteEspecialidadDao().observarDelGrupo(grupoId.valor).first().single().nombreVisible)
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun siUnaFallaNoSeGuardaNinguna() = runTest {
        base.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fallo BEFORE INSERT ON ajustes_especialidad WHEN NEW.orden = 1 " +
                "BEGIN SELECT RAISE(ABORT, 'fallo provocado'); END",
        )
        val (primera, segunda) = ESPECIALIDADES_INICIALES

        assertThrows(SQLiteException::class.java) {
            runBlocking { repositorio.guardar(grupoId, listOf(primera.copy(orden = 2), segunda.copy(orden = 1))) }
        }
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
        assertTrue(outbox().isEmpty())
    }

    @Test
    fun noGuardaLaEspecialidadDeOtroGrupo() = runTest {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { repositorio.guardar(otroGrupoId, listOf(ModelosFicticios.especialidad)) }
        }
        assertTrue(outbox().isEmpty())
    }

    @Test
    fun entregaElCatalogoInicial() = runTest {
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }
}
