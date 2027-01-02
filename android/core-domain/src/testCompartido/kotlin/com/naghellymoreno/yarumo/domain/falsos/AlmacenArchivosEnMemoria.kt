package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.ArchivoPreparado

class AlmacenArchivosEnMemoria : AlmacenArchivos {
    val borradores = mutableSetOf<DocumentoId>()
    val confirmados = mutableSetOf<DocumentoId>()
    val origenes = mutableListOf<String?>()
    var error: ErrorDominio? = null
    var nombreOriginal: String? = null

    override suspend fun nuevaCaptura(id: DocumentoId): String = "capturas/${id.valor}"

    override suspend fun preparar(id: DocumentoId, origen: String?): Resultado<ArchivoPreparado> {
        origenes += origen
        error?.let { return Resultado.Fallo(it) }
        if (id !in confirmados) borradores += id
        return Resultado.Exito(ArchivoPreparado(id, FormatoArchivo.PDF, 1_000, "sha-ficticio", nombreOriginal))
    }

    override suspend fun confirmar(id: DocumentoId): String {
        borradores -= id
        confirmados += id
        return "documentos/${id.valor}"
    }

    override suspend fun descartar(id: DocumentoId) {
        borradores -= id
        confirmados -= id
    }

    override suspend fun listar(): List<DocumentoId> = (borradores + confirmados).toList()

    override suspend fun original(id: DocumentoId): String? = "/ficticio/${id.valor}".takeIf { id in confirmados }

    override suspend fun miniatura(id: DocumentoId): String? = null
}
