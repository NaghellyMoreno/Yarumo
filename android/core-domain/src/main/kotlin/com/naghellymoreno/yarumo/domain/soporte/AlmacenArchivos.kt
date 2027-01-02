package com.naghellymoreno.yarumo.domain.soporte

import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.resultado.Resultado

/** Archivo ya copiado a la app y listo para registrarse como documento. */
data class ArchivoPreparado(
    val id: DocumentoId,
    val formato: FormatoArchivo,
    val tamanoBytes: Long,
    val sha256: String,
    /** Nombre original sin extensión, si dice algo del contenido. */
    val nombreOriginal: String? = null,
)

/**
 * Archivos de los documentos en el almacenamiento privado del celular. Cada uno empieza como
 * borrador y pasa a ser definitivo al guardar el documento, que lleva su mismo id.
 */
interface AlmacenArchivos {
    /** Ruta donde la cámara debe escribir la foto del documento [id]. */
    suspend fun nuevaCaptura(id: DocumentoId): String

    /**
     * Copia el archivo de [origen], o la foto de la cámara si es `null`, y lo deja como borrador.
     * Si ya estaba preparado, devuelve el mismo: se puede repetir después de un cierre inesperado.
     */
    suspend fun preparar(id: DocumentoId, origen: String?): Resultado<ArchivoPreparado>

    /** Convierte el borrador en definitivo y devuelve su ruta. Se puede repetir. */
    suspend fun confirmar(id: DocumentoId): String

    /** Borra el archivo de [id]. Solo se debe llamar si no pertenece a un documento registrado. */
    suspend fun descartar(id: DocumentoId)

    /** Ids de todos los archivos guardados, incluidos los borradores y las fotos sin procesar. */
    suspend fun listar(): List<DocumentoId>

    /** Ruta del archivo de un documento ya guardado, para leerlo. `null` si no está en el celular. */
    suspend fun original(id: DocumentoId): String?

    /** Ruta de la miniatura, que se crea si hace falta. `null` si el archivo no se puede mostrar. */
    suspend fun miniatura(id: DocumentoId): String?
}
