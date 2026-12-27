package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj

/** Registra un documento cuyo archivo ya está guardado en el dispositivo. */
class AgregarDocumento(
    private val documentos: RepositorioDocumentos,
    private val personas: RepositorioPersonas,
    especialidades: RepositorioEspecialidades,
    private val generadorId: GeneradorId,
    reloj: Reloj,
) {
    private val validador = ValidadorMetadatosDocumento(documentos, especialidades, reloj)

    data class Archivo(
        val ruta: String,
        val mime: String,
        val tamanoBytes: Long,
        val sha256: String,
    )

    suspend operator fun invoke(
        actor: Actor,
        pacienteId: PersonaId,
        metadatos: MetadatosDocumento,
        archivo: Archivo,
    ): Resultado<Documento> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val formato = FormatoArchivo.desdeMime(archivo.mime)
            ?: return Resultado.Fallo(ErrorDominio.FormatoNoPermitido)
        if (archivo.tamanoBytes <= 0) return Resultado.Fallo(ErrorDominio.ArchivoVacio)
        if (archivo.tamanoBytes > MAXIMO_BYTES) {
            return Resultado.Fallo(ErrorDominio.ArchivoMuyGrande(MAXIMO_BYTES))
        }
        validador.validar(actor, metadatos)?.let { return Resultado.Fallo(it) }
        personas.errorSiNoEsPaciente(pacienteId)?.let { return Resultado.Fallo(it) }

        val documento = Documento(
            id = DocumentoId(generadorId.nuevo()),
            pacienteId = pacienteId,
            metadatos = metadatos.copy(titulo = metadatos.titulo.trim()),
            rutaArchivo = archivo.ruta,
            formato = formato,
            tamanoBytes = archivo.tamanoBytes,
            sha256 = archivo.sha256,
            textoExtraido = null,
            estadoProceso = EstadoProceso.GUARDADO_LOCAL,
            creadoPor = actor.usuarioId,
        )
        documentos.agregar(documento)
        return Resultado.Exito(documento)
    }

    companion object {
        /** 50 MB: límite por archivo del plan gratuito de Supabase (RF-03). */
        const val MAXIMO_BYTES = 50L * 1024 * 1024
    }
}
