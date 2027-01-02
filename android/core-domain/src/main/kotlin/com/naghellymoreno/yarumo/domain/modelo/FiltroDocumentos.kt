package com.naghellymoreno.yarumo.domain.modelo

import java.time.LocalDate

/**
 * Filtros de la galería (RF-05). Las opciones de un mismo filtro se suman y los filtros distintos
 * se cruzan. Un filtro vacío no limita nada.
 */
data class FiltroDocumentos(
    /** Cada palabra debe estar, al comienzo de una palabra, en el título, el tipo o el texto extraído. */
    val texto: String = "",
    val tipos: Set<TipoDocumentoId> = emptySet(),
    val especialidades: Set<EspecialidadId> = emptySet(),
    /** Ambos días incluidos. Con un rango no salen los documentos sin fecha. */
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null,
    /** Se comparan sin distinguir tildes ni mayúsculas. */
    val partesCuerpo: Set<String> = emptySet(),
    val soloImagenDiagnostica: Boolean = false,
)

/** Lo que muestra una lista. No lleva el texto extraído, que puede ser muy largo. */
data class DocumentoEnLista(
    val id: DocumentoId,
    val tipoId: TipoDocumentoId,
    val titulo: String,
    val fecha: LocalDate?,
    val privado: Boolean,
    val formato: FormatoArchivo,
    val estadoProceso: EstadoProceso,
)
