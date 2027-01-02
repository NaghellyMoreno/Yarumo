package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.DocumentoEnLista
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import kotlinx.coroutines.flow.Flow

/** Documentos del paciente que cumplen el filtro, sin los privados que el actor no puede ver. */
class BuscarDocumentos(private val documentos: RepositorioDocumentos) {
    operator fun invoke(
        actor: Actor,
        pacienteId: PersonaId,
        filtro: FiltroDocumentos,
    ): Flow<List<DocumentoEnLista>> =
        documentos.buscar(pacienteId, filtro, PoliticaAcceso.puedeVerPrivados(actor.rol))
}
