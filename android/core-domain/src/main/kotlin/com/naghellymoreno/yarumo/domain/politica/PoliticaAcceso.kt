package com.naghellymoreno.yarumo.domain.politica

import com.naghellymoreno.yarumo.domain.modelo.Rol

/** Qué puede hacer cada rol (sección 2). Los `when` sin `else` obligan a decidir si se agrega un rol. */
object PoliticaAcceso {

    fun puedeVer(rol: Rol): Boolean = when (rol) {
        Rol.ADMINISTRADOR, Rol.COLABORADOR, Rol.LECTOR -> true
    }

    /** También decide quién puede marcar o desmarcar un registro como privado. */
    fun puedeVerPrivados(rol: Rol): Boolean = when (rol) {
        Rol.ADMINISTRADOR -> true
        Rol.COLABORADOR, Rol.LECTOR -> false
    }

    fun puedeEditar(rol: Rol): Boolean = when (rol) {
        Rol.ADMINISTRADOR, Rol.COLABORADOR -> true
        Rol.LECTOR -> false
    }

    fun puedeGestionarAccesos(rol: Rol): Boolean = when (rol) {
        Rol.ADMINISTRADOR -> true
        Rol.COLABORADOR, Rol.LECTOR -> false
    }

    /** Crear, renombrar, ordenar y ocultar especialidades. */
    fun puedeGestionarCatalogo(rol: Rol): Boolean = when (rol) {
        Rol.ADMINISTRADOR -> true
        Rol.COLABORADOR, Rol.LECTOR -> false
    }

    fun puedeVerRegistro(rol: Rol, privado: Boolean): Boolean =
        if (privado) puedeVerPrivados(rol) else puedeVer(rol)
}
