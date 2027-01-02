package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CrearEspecialidadTest {
    private val especialidades = RepositorioEspecialidadesEnMemoria()
    private val crear = CrearEspecialidad(especialidades, GeneradorIdSecuencial())

    private suspend fun catalogo() = especialidades.observarDelGrupo(GRUPO.id).first()

    @Test
    fun `queda al final y solo la ve su grupo`() = runTest {
        val nueva = crear(ADMINISTRADOR, GRUPO.id, "  Dermatología ").valorExitoso()

        assertEquals("Dermatología", nueva.nombre)
        assertEquals(GRUPO.id, nueva.grupoId)
        assertEquals(ESPECIALIDADES_INICIALES + nueva, catalogo())
        assertEquals(ESPECIALIDADES_INICIALES, especialidades.observarDelGrupo(OTRO_GRUPO.id).first())
    }

    @Test
    fun `solo un administrador la crea`() = runTest {
        listOf(COLABORADOR, LECTOR).forEach {
            assertFallo(ErrorDominio.SinPermiso, crear(it, GRUPO.id, "Dermatología"))
        }
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `no acepta un nombre vacío ni repetido`() = runTest {
        assertFallo(
            ErrorDominio.CampoObligatorio(Campo.NOMBRE_ESPECIALIDAD),
            crear(ADMINISTRADOR, GRUPO.id, " "),
        )
        assertFallo(ErrorDominio.EspecialidadRepetida, crear(ADMINISTRADOR, GRUPO.id, "CARDIOLOGÍA "))
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }
}
