package com.naghellymoreno.yarumo.domain.modelo

import java.time.Instant

/** Lo que la app registra por su cuenta. Crear, editar y eliminar los registra el servidor. */
enum class AccionAuditoria { COMPARTIR }

/** Quién hizo qué y cuándo (RF-11). Nunca lleva el título ni otro contenido del documento. */
data class EventoAuditoria(
    val id: EventoAuditoriaId,
    val accion: AccionAuditoria,
    val documentoId: DocumentoId,
    val usuarioId: UsuarioId,
    val en: Instant,
)
