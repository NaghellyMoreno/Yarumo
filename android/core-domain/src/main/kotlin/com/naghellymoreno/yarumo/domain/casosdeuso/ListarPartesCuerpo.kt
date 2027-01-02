package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import kotlinx.coroutines.flow.Flow

/** Partes del cuerpo ya usadas con el paciente. No revela las de documentos privados. */
class ListarPartesCuerpo(private val documentos: RepositorioDocumentos) {
    operator fun invoke(actor: Actor, pacienteId: PersonaId): Flow<List<String>> =
        documentos.observarPartesCuerpo(pacienteId, PoliticaAcceso.puedeVerPrivados(actor.rol))
}
