package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.comoTodoElDia
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/** Reglas comunes al crear y al editar un pendiente. */
internal suspend fun RepositorioEspecialidades.errorEnPendiente(
    titulo: String,
    especialidadId: EspecialidadId,
): ErrorDominio? = when {
    titulo.isBlank() -> ErrorDominio.CampoObligatorio(Campo.TITULO)
    observar(especialidadId).first() == null -> ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD)
    else -> null
}

internal fun Instant.ajustada(todoElDia: Boolean, zona: ZoneId): Instant =
    if (todoElDia) atZone(zona).toLocalDate().comoTodoElDia(zona) else this

internal fun String?.recortadoONulo(): String? = this?.trim()?.ifEmpty { null }
