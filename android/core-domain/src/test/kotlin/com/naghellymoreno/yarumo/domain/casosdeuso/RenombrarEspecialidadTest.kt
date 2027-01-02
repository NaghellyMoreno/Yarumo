package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RenombrarEspecialidadTest {
    private val especialidades = RepositorioEspecialidadesEnMemoria()
    private val renombrar = RenombrarEspecialidad(especialidades)

    private suspend fun catalogo() = especialidades.observarDelGrupo(GRUPO.id).first()

    @Test
    fun `cambia el nombre solo para el grupo`() = runTest {
        renombrar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, " Corazón ").valorExitoso()

        assertEquals("Corazón", catalogo().single { it.id == CARDIOLOGIA }.nombre)
        assertEquals(ESPECIALIDADES_INICIALES, especialidades.observarDelGrupo(OTRO_GRUPO.id).first())
    }

    @Test
    fun `solo un administrador la renombra`() = runTest {
        listOf(COLABORADOR, LECTOR).forEach {
            assertFallo(ErrorDominio.SinPermiso, renombrar(it, GRUPO.id, CARDIOLOGIA, "Corazón"))
        }
        assertEquals(ESPECIALIDADES_INICIALES, catalogo())
    }

    @Test
    fun `valida el nombre y que exista`() = runTest {
        assertFallo(
            ErrorDominio.CampoObligatorio(Campo.NOMBRE_ESPECIALIDAD),
            renombrar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, ""),
        )
        assertFallo(ErrorDominio.EspecialidadRepetida, renombrar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, "neurología"))
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            renombrar(ADMINISTRADOR, GRUPO.id, EspecialidadId(uuidFicticio(99)), "Corazón"),
        )
    }

    @Test
    fun `puede cambiar solo las mayúsculas de su propio nombre`() = runTest {
        assertEquals(
            "CARDIOLOGÍA",
            renombrar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA, "CARDIOLOGÍA").valorExitoso().nombre,
        )
    }
}
