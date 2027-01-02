package com.naghellymoreno.yarumo.domain.politica

import com.naghellymoreno.yarumo.domain.modelo.Rol
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PoliticaAccesoTest {

    private fun rolesQue(permiso: (Rol) -> Boolean) = Rol.entries.filter(permiso).toSet()

    @Test
    fun `todos los roles pueden ver`() =
        assertEquals(Rol.entries.toSet(), rolesQue(PoliticaAcceso::puedeVer))

    @Test
    fun `solo el administrador ve privados`() =
        assertEquals(setOf(Rol.ADMINISTRADOR), rolesQue(PoliticaAcceso::puedeVerPrivados))

    @Test
    fun `el lector no puede editar`() =
        assertEquals(setOf(Rol.ADMINISTRADOR, Rol.COLABORADOR), rolesQue(PoliticaAcceso::puedeEditar))

    @Test
    fun `solo el administrador gestiona accesos`() =
        assertEquals(setOf(Rol.ADMINISTRADOR), rolesQue(PoliticaAcceso::puedeGestionarAccesos))

    @Test
    fun `solo el administrador gestiona el catálogo`() =
        assertEquals(setOf(Rol.ADMINISTRADOR), rolesQue(PoliticaAcceso::puedeGestionarCatalogo))

    @Test
    fun `la visibilidad de un registro depende de si es privado`() {
        assertEquals(setOf(Rol.ADMINISTRADOR), rolesQue { PoliticaAcceso.puedeVerRegistro(it, privado = true) })
        assertEquals(Rol.entries.toSet(), rolesQue { PoliticaAcceso.puedeVerRegistro(it, privado = false) })
    }
}
