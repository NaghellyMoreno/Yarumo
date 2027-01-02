package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio

/** Reglas del nombre que comparten [CrearEspecialidad] y [RenombrarEspecialidad]. */
internal fun List<Especialidad>.errorDeNombre(nombre: String, propia: EspecialidadId? = null): ErrorDominio? = when {
    nombre.isBlank() -> ErrorDominio.CampoObligatorio(Campo.NOMBRE_ESPECIALIDAD)
    any { it.id != propia && it.nombre.equals(nombre.trim(), ignoreCase = true) } -> ErrorDominio.EspecialidadRepetida
    else -> null
}
