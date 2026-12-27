package com.naghellymoreno.yarumo.domain.modelo

import java.time.Instant

enum class TipoPendiente { EXAMEN, CONSULTA, CITA, PROCEDIMIENTO, MEDICAMENTO_POR_RECLAMAR }

enum class EstadoPendiente { PENDIENTE, REALIZADO, CANCELADO }

data class Pendiente(
    val id: PendienteId,
    val pacienteId: PersonaId,
    val especialidadId: EspecialidadId,
    val tipo: TipoPendiente,
    val titulo: String,
    val fechaHora: Instant?,
    val lugar: String?,
    val notas: String?,
    val estado: EstadoPendiente,
    /** Pedido por RF-06. La tabla de 7.1 aún no tiene esta columna. */
    val documentoOrigenId: DocumentoId?,
)
