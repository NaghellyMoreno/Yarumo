package com.naghellymoreno.yarumo.ui

import androidx.annotation.StringRes
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio

/** Texto para cada regla incumplida en personas, filiaciones y documentos. */
@StringRes
internal fun ErrorDominio.texto(): Int = when (this) {
    ErrorDominio.SinPermiso -> R.string.error_sin_permiso
    is ErrorDominio.NoEncontrado -> when (entidad) {
        Entidad.DOCUMENTO -> R.string.error_documento_no_encontrado
        Entidad.ESPECIALIDAD -> R.string.error_especialidad_no_encontrada
        Entidad.PENDIENTE -> R.string.error_pendiente_no_encontrado
        else -> R.string.error_no_encontrado
    }
    is ErrorDominio.CampoObligatorio -> when (campo) {
        Campo.NOMBRES -> R.string.error_nombres_obligatorios
        Campo.NOMBRE_GRUPO -> R.string.error_grupo_obligatorio
        Campo.NOMBRE_ESPECIALIDAD -> R.string.error_especialidad_obligatoria
        Campo.TITULO -> R.string.error_titulo_obligatorio
        Campo.FECHA_PENDIENTE -> R.string.recordatorios_sin_fecha
        else -> R.string.error_guardar
    }
    is ErrorDominio.FechaFutura -> R.string.error_fecha_futura
    ErrorDominio.FallecimientoAntesDeNacimiento -> R.string.error_fallecimiento_antes
    ErrorDominio.FechaFallecimientoSinFallecido -> R.string.error_fallecimiento_sin_marcar
    ErrorDominio.MismaPersona -> R.string.error_misma_persona
    ErrorDominio.FiliacionRepetida -> R.string.error_filiacion_repetida
    ErrorDominio.MaximoProgenitoresBiologicos -> R.string.error_maximo_progenitores
    ErrorDominio.CicloEnFiliacion -> R.string.error_ciclo
    ErrorDominio.ProgenitorNoEsMayor -> R.string.error_progenitor_no_es_mayor
    ErrorDominio.ParejaVigenteRepetida -> R.string.error_pareja_repetida
    ErrorDominio.EspecialidadRepetida -> R.string.error_especialidad_repetida
    ErrorDominio.EspecialidadGeneralObligatoria -> R.string.error_especialidad_general
    ErrorDominio.FormatoNoPermitido -> R.string.error_formato_no_permitido
    ErrorDominio.ArchivoVacio -> R.string.error_archivo_vacio
    is ErrorDominio.ArchivoMuyGrande -> R.string.error_archivo_muy_grande
    ErrorDominio.EspacioInsuficiente -> R.string.error_espacio_insuficiente
    ErrorDominio.ArchivoNoDisponible -> R.string.error_archivo_no_disponible
    ErrorDominio.ArchivoIlegible -> R.string.error_archivo_ilegible
    else -> R.string.error_guardar
}
