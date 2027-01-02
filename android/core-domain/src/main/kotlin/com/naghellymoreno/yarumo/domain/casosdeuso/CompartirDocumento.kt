package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.AccionAuditoria
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoria
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoriaId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAuditoria
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj

/**
 * Entrega el archivo que el usuario ya confirmó compartir. Puede hacerlo quien puede ver el documento.
 *
 * Primero registra el evento: si no se puede registrar, no se comparte. La app no sabe si después se
 * cierra el selector sin elegir otra app, así que el evento significa "confirmó compartir".
 */
class CompartirDocumento(
    private val documentos: RepositorioDocumentos,
    private val archivos: AlmacenArchivos,
    private val auditoria: RepositorioAuditoria,
    private val ids: GeneradorId,
    private val reloj: Reloj,
) {
    data class Archivo(val ruta: String, val titulo: String, val formato: FormatoArchivo)

    suspend operator fun invoke(actor: Actor, id: DocumentoId): Resultado<Archivo> {
        val documento = documentos.obtenerVisible(actor, id)
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO))
        val ruta = archivos.original(id) ?: return Resultado.Fallo(ErrorDominio.ArchivoNoDisponible)
        auditoria.registrar(
            EventoAuditoria(
                EventoAuditoriaId(ids.nuevo()), AccionAuditoria.COMPARTIR, id, actor.usuarioId, reloj.ahora(),
            ),
        )
        return Resultado.Exito(Archivo(ruta, documento.metadatos.titulo, documento.formato))
    }
}
