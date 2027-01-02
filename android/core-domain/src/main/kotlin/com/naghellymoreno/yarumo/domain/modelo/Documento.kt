package com.naghellymoreno.yarumo.domain.modelo

import java.time.LocalDate

enum class FormatoArchivo(val mime: String) {
    PDF("application/pdf"),
    JPEG("image/jpeg"),
    PNG("image/png"),
    ;

    companion object {
        fun desdeMime(mime: String): FormatoArchivo? =
            entries.find { it.mime.equals(mime.trim(), ignoreCase = true) }
    }
}

/** Lo único de un documento que puede cambiar después de agregarlo (sección 8.3). */
data class MetadatosDocumento(
    val especialidadId: EspecialidadId,
    val tipoId: TipoDocumentoId,
    val titulo: String,
    val fechaDocumento: LocalDate? = null,
    val parteCuerpo: String? = null,
    val privado: Boolean = false,
) {
    /** Como se guarda: sin espacios sobrantes y sin una parte del cuerpo en blanco. */
    internal fun recortados() =
        copy(titulo = titulo.trim(), parteCuerpo = parteCuerpo?.trim()?.ifEmpty { null })
}

/** El archivo es inmutable: ruta, formato, tamaño y sha256 no cambian. */
data class Documento(
    val id: DocumentoId,
    val pacienteId: PersonaId,
    val metadatos: MetadatosDocumento,
    val rutaArchivo: String,
    val formato: FormatoArchivo,
    val tamanoBytes: Long,
    val sha256: String,
    val textoExtraido: String?,
    val estadoProceso: EstadoProceso,
    val creadoPor: UsuarioId,
)
