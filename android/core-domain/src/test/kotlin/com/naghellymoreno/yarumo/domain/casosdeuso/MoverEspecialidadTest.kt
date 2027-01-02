package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad.Direccion
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MoverEspecialidadTest {
    private val especialidades = RepositorioEspecialidadesEnMemoria()
    private val mover = MoverEspecialidad(especialidades)

    private suspend fun catalogo() = especialidades.observarDelGrupo(GRUPO.id).first()

    @Test
    fun `cambia de lugar con la vecina en las dos direcciones`() = runTest {
        mover(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, Direccion.ARRIBA).valorExitoso()
        assertEquals(listOf(CARDIOLOGIA, NEUROLOGIA), catalogo().map { it.id }.subList(2, 4))

        mover(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, Direccion.ABAJO).valorExitoso()
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `en los extremos no cambia nada`() = runTest {
        mover(ADMINISTRADOR, GRUPO.id, ESPECIALIDADES_INICIALES.first().id, Direccion.ARRIBA).valorExitoso()
        mover(ADMINISTRADOR, GRUPO.id, ESPECIALIDAD_GENERAL, Direccion.ABAJO).valorExitoso()
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `mueve aunque dos tengan el mismo orden`() = runTest {
        val neurologia = catalogo().single { it.id == NEUROLOGIA }
        especialidades.guardar(GRUPO.id, listOf(neurologia.copy(orden = 4)))
        assertEquals(listOf(CARDIOLOGIA, NEUROLOGIA), catalogo().map { it.id }.subList(2, 4))

        mover(ADMINISTRADOR, GRUPO.id, NEUROLOGIA, Direccion.ARRIBA).valorExitoso()
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `solo un administrador ordena`() = runTest {
        listOf(COLABORADOR, LECTOR).forEach {
            assertFallo(ErrorDominio.SinPermiso, mover(it, GRUPO.id, CARDIOLOGIA, Direccion.ARRIBA))
        }
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `falla si no existe`() = runTest {
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            mover(ADMINISTRADOR, GRUPO.id, EspecialidadId(uuidFicticio(99)), Direccion.ARRIBA),
        )
    }
}
