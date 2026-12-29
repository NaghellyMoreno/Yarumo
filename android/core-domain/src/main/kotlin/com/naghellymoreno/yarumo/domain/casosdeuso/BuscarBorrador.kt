package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos

/** Encuentra un archivo que quedó sin documento porque la app se cerró antes de guardarlo (RNF-06). */
class BuscarBorrador(
    private val documentos: RepositorioDocumentos,
    private val archivos: AlmacenArchivos,
) {
    suspend operator fun invoke(): DocumentoId? = archivos.listar().firstOrNull { !documentos.estaRegistrado(it) }
}
