package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.LocalDate

/** Reglas de los datos de una persona, iguales al crearla y al editarla. */
internal fun validarDatosPersona(
    nombres: String,
    nacimiento: LocalDate?,
    fallecido: Boolean,
    fallecimiento: LocalDate?,
    hoy: LocalDate,
): ErrorDominio? = when {
    nombres.isBlank() -> ErrorDominio.CampoObligatorio(Campo.NOMBRES)
    nacimiento != null && nacimiento.isAfter(hoy) -> ErrorDominio.FechaFutura(Campo.FECHA_NACIMIENTO)
    fallecimiento == null -> null
    !fallecido -> ErrorDominio.FechaFallecimientoSinFallecido
    fallecimiento.isAfter(hoy) -> ErrorDominio.FechaFutura(Campo.FECHA_FALLECIMIENTO)
    nacimiento != null && fallecimiento.isBefore(nacimiento) -> ErrorDominio.FallecimientoAntesDeNacimiento
    else -> null
}
