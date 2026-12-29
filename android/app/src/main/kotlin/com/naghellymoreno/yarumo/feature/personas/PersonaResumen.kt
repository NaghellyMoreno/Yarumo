package com.naghellymoreno.yarumo.feature.personas

import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** Lo que muestran las listas de personas. */
data class PersonaResumen(
    val id: PersonaId,
    val nombre: String,
    val edad: Int?,
    val fallecido: Boolean,
    val esPaciente: Boolean,
)

internal val Persona.nombreCompleto: String get() = "$nombres $apellidos".trim()

internal fun Persona.resumen(hoy: LocalDate) = PersonaResumen(id, nombreCompleto, edad(hoy), fallecido, esPaciente)

/** Personas del grupo de este celular. No emite nada hasta que el grupo exista. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun RepositorioPersonas.observarDeLaSesion(almacen: AlmacenSesion): Flow<List<Persona>> =
    almacen.sesion.filterNotNull().map { it.grupoId }.distinctUntilChanged().flatMapLatest(::observarDelGrupo)
