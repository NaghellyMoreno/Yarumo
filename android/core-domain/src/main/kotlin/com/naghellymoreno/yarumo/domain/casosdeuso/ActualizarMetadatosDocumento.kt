package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.Reloj

/** Cambia solo los metadatos. El archivo y su estado de proceso se conservan. */
class ActualizarMetadatosDocumento(
    private val documentos: RepositorioDocumentos,
    especialidades: RepositorioEspecialidades,
    reloj: Reloj,
) {
    private val validador = ValidadorMetadatosDocumento(documentos, especialidades, reloj)

    suspend operator fun invoke(
        actor: Actor,
        documentoId: DocumentoId,
        metadatos: MetadatosDocumento,
    ): Resultado<Documento> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val documento = documentos.obtenerVisible(actor, documentoId)
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO))
        validador.validar(actor, metadatos)?.let { return Resultado.Fallo(it) }

        val nuevos = metadatos.copy(titulo = metadatos.titulo.trim())
        documentos.actualizarMetadatos(documentoId, nuevos)
        return Resultado.Exito(documento.copy(metadatos = nuevos))
    }
}
