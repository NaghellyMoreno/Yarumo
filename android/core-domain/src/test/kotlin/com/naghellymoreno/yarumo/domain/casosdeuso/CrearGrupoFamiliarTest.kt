package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.AlmacenSesionEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CrearGrupoFamiliarTest {
    private val almacen = AlmacenSesionEnMemoria()
    private val personas = RepositorioPersonasEnMemoria()
    private val crear = CrearGrupoFamiliar(almacen, personas, GeneradorIdSecuencial())

    @Test
    fun `crea el grupo y deja al usuario local como administrador`() = runTest {
        val grupo = crear(" Familia Ficticia ").valorExitoso()

        assertEquals("Familia Ficticia", grupo.nombre)
        assertEquals(grupo, personas.observarGrupo(grupo.id).first())
        assertEquals(grupo.id, almacen.sesion.value?.grupoId)
        assertEquals(Rol.ADMINISTRADOR, almacen.sesion.value?.actor?.rol)
    }

    @Test
    fun `exige un nombre y no guarda nada`() = runTest {
        assertFallo(ErrorDominio.CampoObligatorio(Campo.NOMBRE_GRUPO), crear("  "))
        assertNull(almacen.sesion.value)
    }

    @Test
    fun `si ya existe no lo cambia`() = runTest {
        val primero = crear("Familia Ficticia").valorExitoso()
        assertEquals(primero, crear("Otro nombre").valorExitoso())
    }

    @Test
    fun `reintenta con los mismos ids si solo se guardó la sesión`() = runTest {
        val sesion = SesionLocal(UsuarioId(uuidFicticio(9)), GRUPO.id)
        almacen.sesion.value = sesion

        assertEquals(GRUPO, crear(GRUPO.nombre).valorExitoso())
        assertEquals(sesion, almacen.sesion.value)
    }
}
