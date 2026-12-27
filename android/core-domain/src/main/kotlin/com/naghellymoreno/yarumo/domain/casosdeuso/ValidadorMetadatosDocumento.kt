package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlinx.coroutines.flow.first

/** Reglas de metadatos que comparten [AgregarDocumento] y [ActualizarMetadatosDocumento]. */
internal class ValidadorMetadatosDocumento(
    private val documentos: RepositorioDocumentos,
    private val especialidades: RepositorioEspecialidades,
    private val reloj: Reloj,
) {
    suspend fun validar(actor: Actor, metadatos: MetadatosDocumento): ErrorDominio? {
        val fecha = metadatos.fechaDocumento
        return when {
            metadatos.privado && !PoliticaAcceso.puedeVerPrivados(actor.rol) -> ErrorDominio.SinPermiso
            metadatos.titulo.isBlank() -> ErrorDominio.CampoObligatorio(Campo.TITULO)
            fecha != null && fecha.isAfter(reloj.hoy()) -> ErrorDominio.FechaFutura(Campo.FECHA_DOCUMENTO)
            especialidades.observar(metadatos.especialidadId).first() == null ->
                ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD)
            documentos.observarTipos().first().none { it.id == metadatos.tipoId } ->
                ErrorDominio.NoEncontrado(Entidad.TIPO_DOCUMENTO)
            else -> null
        }
    }
}
