package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.AuditoriaDao
import com.naghellymoreno.yarumo.data.entidad.EventoAuditoriaEntidad
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoria
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAuditoria
import javax.inject.Inject

class RepositorioAuditoriaRoom @Inject constructor(private val auditoria: AuditoriaDao) : RepositorioAuditoria {
    override suspend fun registrar(evento: EventoAuditoria) = auditoria.agregar(
        EventoAuditoriaEntidad(
            id = evento.id.valor,
            usuarioId = evento.usuarioId.valor,
            accion = evento.accion,
            entidad = "documentos",
            entidadId = evento.documentoId.valor,
            en = evento.en,
        ),
    )
}
