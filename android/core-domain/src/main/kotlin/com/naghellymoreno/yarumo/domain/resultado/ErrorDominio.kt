package com.naghellymoreno.yarumo.domain.resultado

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
}

enum class Entidad { GRUPO, PERSONA }

enum class Campo { NOMBRES, FECHA_NACIMIENTO, FECHA_FALLECIMIENTO }
