package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.FiliacionId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import kotlinx.coroutines.flow.first

class VincularProgenitor(
    private val personas: RepositorioPersonas,
    private val filiaciones: RepositorioFiliaciones,
    private val generadorId: GeneradorId,
) {
    suspend operator fun invoke(
        actor: Actor,
        hijoId: PersonaId,
        progenitorId: PersonaId,
        tipo: TipoFiliacion,
    ): Resultado<Filiacion> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        if (hijoId == progenitorId) return Resultado.Fallo(ErrorDominio.MismaPersona)
        val hijo = personas.observar(hijoId).first()
        val progenitor = personas.observar(progenitorId).first()
        if (hijo == null || progenitor == null) {
            return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PERSONA))
        }
        if (hijo.grupoId != progenitor.grupoId) return Resultado.Fallo(ErrorDominio.GruposDistintos)

        val existentes = filiaciones.observarDelGrupo(hijo.grupoId).first()
        validar(hijo, progenitor, tipo, existentes)?.let { return Resultado.Fallo(it) }

        val filiacion = Filiacion(FiliacionId(generadorId.nuevo()), hijoId, progenitorId, tipo)
        filiaciones.guardar(filiacion)
        return Resultado.Exito(filiacion)
    }

    private fun validar(
        hijo: Persona,
        progenitor: Persona,
        tipo: TipoFiliacion,
        existentes: List<Filiacion>,
    ): ErrorDominio? {
        val delHijo = existentes.filter { it.hijoId == hijo.id }
        val biologicos = delHijo.count { it.tipo == TipoFiliacion.BIOLOGICA }
        val nacimientoHijo = hijo.fechaNacimiento
        val nacimientoProgenitor = progenitor.fechaNacimiento
        return when {
            delHijo.any { it.progenitorId == progenitor.id } -> ErrorDominio.FiliacionRepetida
            tipo == TipoFiliacion.BIOLOGICA && biologicos >= MAXIMO_BIOLOGICOS ->
                ErrorDominio.MaximoProgenitoresBiologicos
            esAncestro(hijo.id, progenitor.id, existentes) -> ErrorDominio.CicloEnFiliacion
            nacimientoHijo != null && nacimientoProgenitor != null &&
                !nacimientoProgenitor.isBefore(nacimientoHijo) -> ErrorDominio.ProgenitorNoEsMayor
            else -> null
        }
    }

    /** Sube por el grafo desde [persona]. Recuerda lo visitado para terminar aunque los datos traigan un ciclo. */
    private fun esAncestro(
        candidato: PersonaId,
        persona: PersonaId,
        existentes: List<Filiacion>,
    ): Boolean {
        val progenitores = existentes.groupBy({ it.hijoId }, { it.progenitorId })
        val visitados = mutableSetOf<PersonaId>()
        val porVisitar = ArrayDeque(listOf(persona))
        while (porVisitar.isNotEmpty()) {
            val actual = porVisitar.removeFirst()
            if (actual == candidato) return true
            if (visitados.add(actual)) porVisitar.addAll(progenitores[actual].orEmpty())
        }
        return false
    }

    private companion object {
        const val MAXIMO_BIOLOGICOS = 2
    }
}
