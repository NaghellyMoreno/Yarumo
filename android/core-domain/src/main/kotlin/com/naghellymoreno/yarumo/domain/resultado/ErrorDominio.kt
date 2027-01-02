package com.naghellymoreno.yarumo.domain.resultado

import kotlin.time.Duration

/** Reglas incumplidas. No llevan textos: la presentación los traduce desde strings.xml. */
sealed interface ErrorDominio {
    data object SinPermiso : ErrorDominio

    data class NoEncontrado(val entidad: Entidad) : ErrorDominio

    data class CampoObligatorio(val campo: Campo) : ErrorDominio

    data class FechaFutura(val campo: Campo) : ErrorDominio

    // Personas
    data object FallecimientoAntesDeNacimiento : ErrorDominio

    data object FechaFallecimientoSinFallecido : ErrorDominio

    data object YaEsPaciente : ErrorDominio

    // Filiaciones y parejas
    data object MismaPersona : ErrorDominio

    data object GruposDistintos : ErrorDominio

    data object FiliacionRepetida : ErrorDominio

    data object MaximoProgenitoresBiologicos : ErrorDominio

    data object CicloEnFiliacion : ErrorDominio

    data object ProgenitorNoEsMayor : ErrorDominio

    data object FinAntesDeInicio : ErrorDominio

    data object ParejaVigenteRepetida : ErrorDominio

    // Documentos y pendientes
    data object NoEsPaciente : ErrorDominio

    data object FormatoNoPermitido : ErrorDominio

    data object ArchivoVacio : ErrorDominio

    data class ArchivoMuyGrande(val maximoBytes: Long) : ErrorDominio

    data object EspacioInsuficiente : ErrorDominio

    data object ArchivoIlegible : ErrorDominio

    /** El archivo del documento no está en este celular. */
    data object ArchivoNoDisponible : ErrorDominio

    data object DocumentoDeOtroPaciente : ErrorDominio

    // Especialidades
    data object EspecialidadRepetida : ErrorDominio

    data object EspecialidadGeneralObligatoria : ErrorDominio

    // Antecedentes
    data object EdadDiagnosticoNegativa : ErrorDominio

    data object EdadDiagnosticoMayorQueEdad : ErrorDominio

    // Bloqueo de la app
    data object PinFormatoInvalido : ErrorDominio

    data object PinObvio : ErrorDominio

    data object PinIncorrecto : ErrorDominio

    data object PinYaConfigurado : ErrorDominio

    data object PinNoConfigurado : ErrorDominio

    data class EsperaPorIntentos(val restante: Duration) : ErrorDominio
}

enum class Entidad { GRUPO, PERSONA, ESPECIALIDAD, TIPO_DOCUMENTO, DOCUMENTO, PENDIENTE }

enum class Campo {
    NOMBRE_GRUPO,
    NOMBRES,
    FECHA_NACIMIENTO,
    FECHA_FALLECIMIENTO,
    TITULO,
    FECHA_DOCUMENTO,
    FECHA_PENDIENTE,
    CONDICION,
    NOMBRE_ESPECIALIDAD,
}
