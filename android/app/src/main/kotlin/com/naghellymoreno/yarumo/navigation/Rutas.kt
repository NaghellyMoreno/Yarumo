package com.naghellymoreno.yarumo.navigation

import kotlinx.serialization.Serializable

/** Rutas tipadas de la app: una por pantalla. */
@Serializable
sealed interface Ruta {
    @Serializable
    data object Bloqueo : Ruta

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
}
