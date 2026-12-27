package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import kotlinx.coroutines.flow.first

/** Comprobaciones de existencia que comparten varios casos de uso. */
internal suspend fun RepositorioPersonas.errorSiNoEsPaciente(id: PersonaId): ErrorDominio? {
    val persona = observar(id).first() ?: return ErrorDominio.NoEncontrado(Entidad.PERSONA)
    return if (persona.esPaciente) null else ErrorDominio.NoEsPaciente
}

/** Un documento privado se trata como inexistente si el actor no puede verlo, igual que hará la RLS. */
internal suspend fun RepositorioDocumentos.obtenerVisible(actor: Actor, id: DocumentoId): Documento? =
    observar(id).first()?.takeIf { PoliticaAcceso.puedeVerRegistro(actor.rol, it.metadatos.privado) }
