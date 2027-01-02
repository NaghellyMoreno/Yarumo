package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoria

/** Guarda los eventos en el celular. El envío al servidor llega con T-36. */
interface RepositorioAuditoria {
    suspend fun registrar(evento: EventoAuditoria)
}
