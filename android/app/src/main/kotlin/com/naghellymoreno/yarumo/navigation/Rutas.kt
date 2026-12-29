package com.naghellymoreno.yarumo.navigation

import kotlinx.serialization.Serializable

/** Rutas tipadas de la app: una por pantalla. El bloqueo no es una ruta: cubre a las demás. */
@Serializable
sealed interface Ruta {
    @Serializable
    data object SelectorPaciente : Ruta

    @Serializable
    data object InicioPaciente : Ruta

    @Serializable
    data object Especialidades : Ruta

    @Serializable
    data object Pendientes : Ruta

    @Serializable
    data object Archivos : Ruta

    @Serializable
    data object Antecedentes : Ruta

    @Serializable
    data object Arbol : Ruta

    @Serializable
    data object Familia : Ruta

    @Serializable
    data object Ajustes : Ruta

    @Serializable
    data object Personas : Ruta

    /** Crea una persona, o edita la de [personaId]. */
    @Serializable
    data class FormularioPersona(val personaId: String? = null, val comoPaciente: Boolean = false) : Ruta

    @Serializable
    data class DetallePersona(val personaId: String) : Ruta
}
