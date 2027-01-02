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

    /** [accion] es el botón que se tocó en la notificación, si se llegó desde ella. */
    @Serializable
    data class DetallePendiente(val pendienteId: String, val accion: String? = null) : Ruta

    /** Crea un pendiente del paciente elegido, o edita el de [pendienteId]. */
    @Serializable
    data class FormularioPendiente(val pendienteId: String? = null, val reprogramar: Boolean = false) : Ruta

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

    /** Llena los datos del archivo que viene de [origen], o de la cámara o de un borrador si es `null`. */
    @Serializable
    data class FormularioDocumento(
        val documentoId: String,
        val origen: String? = null,
        val recuperado: Boolean = false,
    ) : Ruta

    @Serializable
    data class DetalleDocumento(val documentoId: String) : Ruta

    @Serializable
    data class VisorDocumento(val documentoId: String) : Ruta

    @Serializable
    data class DetalleEspecialidad(val especialidadId: String) : Ruta

    /** Solo para administradores. */
    @Serializable
    data object CatalogoEspecialidades : Ruta

    @Serializable
    data class DetallePersona(val personaId: String) : Ruta
}
