package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.MetadatosDocumento
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.ArchivoPreparado
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlinx.coroutines.flow.first

/**
 * Registra un documento cuyo archivo ya está preparado. Primero deja el archivo en su lugar
 * definitivo y después crea la fila: si algo falla, el archivo se conserva y se puede repetir.
 */
class AgregarDocumento(
    private val documentos: RepositorioDocumentos,
    private val personas: RepositorioPersonas,
    especialidades: RepositorioEspecialidades,
    private val archivos: AlmacenArchivos,
    reloj: Reloj,
) {
    private val validador = ValidadorMetadatosDocumento(documentos, especialidades, reloj)

    suspend operator fun invoke(
        actor: Actor,
        pacienteId: PersonaId,
        metadatos: MetadatosDocumento,
        archivo: ArchivoPreparado,
    ): Resultado<Documento> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        // Ya se guardó, pero la app se cerró antes de avisarlo.
        documentos.observar(archivo.id).first()?.let { return Resultado.Exito(it) }
        if (archivo.tamanoBytes <= 0) return Resultado.Fallo(ErrorDominio.ArchivoVacio)
        if (archivo.tamanoBytes > MAXIMO_BYTES) {
            return Resultado.Fallo(ErrorDominio.ArchivoMuyGrande(MAXIMO_BYTES))
        }
        validador.validar(actor, metadatos)?.let { return Resultado.Fallo(it) }
        personas.errorSiNoEsPaciente(pacienteId)?.let { return Resultado.Fallo(it) }

        val documento = Documento(
            id = archivo.id,
            pacienteId = pacienteId,
            metadatos = metadatos.copy(titulo = metadatos.titulo.trim()),
            rutaArchivo = archivos.confirmar(archivo.id),
            formato = archivo.formato,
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
