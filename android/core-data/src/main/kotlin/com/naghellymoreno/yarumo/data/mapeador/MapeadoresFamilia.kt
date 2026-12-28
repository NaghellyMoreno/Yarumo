package com.naghellymoreno.yarumo.data.mapeador

import com.naghellymoreno.yarumo.data.entidad.AccesoEntidad
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.FiliacionEntidad
import com.naghellymoreno.yarumo.data.entidad.GrupoFamiliarEntidad
import com.naghellymoreno.yarumo.data.entidad.ParejaEntidad
import com.naghellymoreno.yarumo.data.entidad.PersonaEntidad
import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.AccesoId
import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.FiliacionId
import com.naghellymoreno.yarumo.domain.modelo.GrupoFamiliar
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import com.naghellymoreno.yarumo.domain.modelo.ParejaId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId

internal fun GrupoFamiliarEntidad.aDominio() = GrupoFamiliar(
    id = GrupoId(id),
    nombre = nombre,
)

internal fun GrupoFamiliar.aEntidad(sync: ColumnasSync) = GrupoFamiliarEntidad(
    id = id.valor,
    nombre = nombre,
    sync = sync,
)

internal fun PersonaEntidad.aDominio() = Persona(
    id = PersonaId(id),
    grupoId = GrupoId(grupoId),
    nombres = nombres,
    apellidos = apellidos,
    sexo = sexo,
    fechaNacimiento = fechaNacimiento,
    fallecido = fallecido,
    fechaFallecimiento = fechaFallecimiento,
    esPaciente = esPaciente,
    notas = notas,
)

internal fun Persona.aEntidad(sync: ColumnasSync) = PersonaEntidad(
    id = id.valor,
    grupoId = grupoId.valor,
    nombres = nombres,
    apellidos = apellidos,
    sexo = sexo,
    fechaNacimiento = fechaNacimiento,
    fallecido = fallecido,
    fechaFallecimiento = fechaFallecimiento,
    esPaciente = esPaciente,
    notas = notas,
    sync = sync,
)

internal fun FiliacionEntidad.aDominio() = Filiacion(
    id = FiliacionId(id),
    hijoId = PersonaId(hijoId),
    progenitorId = PersonaId(progenitorId),
    tipo = tipo,
)

internal fun Filiacion.aEntidad(sync: ColumnasSync) = FiliacionEntidad(
    id = id.valor,
    hijoId = hijoId.valor,
    progenitorId = progenitorId.valor,
    tipo = tipo,
    sync = sync,
)

internal fun ParejaEntidad.aDominio() = Pareja(
    id = ParejaId(id),
    personaAId = PersonaId(personaAId),
    personaBId = PersonaId(personaBId),
    desde = desde,
    hasta = hasta,
)

internal fun Pareja.aEntidad(sync: ColumnasSync) = ParejaEntidad(
    id = id.valor,
    personaAId = personaAId.valor,
    personaBId = personaBId.valor,
    desde = desde,
    hasta = hasta,
    sync = sync,
)

internal fun AccesoEntidad.aDominio() = Acceso(
    id = AccesoId(id),
    pacienteId = PersonaId(pacienteId),
    usuarioId = UsuarioId(usuarioId),
    rol = rol,
    estado = estado,
)

internal fun Acceso.aEntidad(sync: ColumnasSync) = AccesoEntidad(
    id = id.valor,
    pacienteId = pacienteId.valor,
    usuarioId = usuarioId.valor,
    rol = rol,
    estado = estado,
    sync = sync,
)
