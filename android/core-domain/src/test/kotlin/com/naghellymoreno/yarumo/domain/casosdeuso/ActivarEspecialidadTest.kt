package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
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

class ActivarEspecialidadTest {
    private val especialidades = RepositorioEspecialidadesEnMemoria()
    private val activar = ActivarEspecialidad(especialidades)

    private suspend fun catalogo() = especialidades.observarDelGrupo(GRUPO.id).first()

    @Test
    fun `oculta una especialidad sin borrarla y la vuelve a mostrar`() = runTest {
        activar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, activa = false).valorExitoso()
        assertEquals(listOf(CARDIOLOGIA), catalogo().filterNot { it.activa }.map { it.id })

        activar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, activa = true).valorExitoso()
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `solo un administrador la oculta`() = runTest {
        listOf(COLABORADOR, LECTOR).forEach {
            assertFallo(ErrorDominio.SinPermiso, activar(it, GRUPO.id, CARDIOLOGIA, activa = false))
        }
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `la general no se oculta`() = runTest {
        assertFallo(
            ErrorDominio.EspecialidadGeneralObligatoria,
            activar(ADMINISTRADOR, GRUPO.id, ESPECIALIDAD_GENERAL, activa = false),
        )
    }

    @Test
    fun `falla si no existe`() = runTest {
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            activar(ADMINISTRADOR, GRUPO.id, EspecialidadId(uuidFicticio(99)), activa = false),
        )
    }
}
