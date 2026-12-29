package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos

/** Borra un archivo que el usuario decidió no guardar. Nunca toca el de un documento (RNF-07). */
class DescartarBorrador(
    private val documentos: RepositorioDocumentos,
    private val archivos: AlmacenArchivos,
) {
    /** Devuelve `false` si el archivo ya pertenece a un documento y por eso se conservó. */
    suspend operator fun invoke(id: DocumentoId): Boolean {
        if (documentos.estaRegistrado(id)) return false
        archivos.descartar(id)
        return true
    }
}
