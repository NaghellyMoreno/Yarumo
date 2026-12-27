package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import java.time.Instant
import kotlinx.coroutines.flow.first

class CrearPendiente(
    private val pendientes: RepositorioPendientes,
    private val personas: RepositorioPersonas,
    private val especialidades: RepositorioEspecialidades,
    private val documentos: RepositorioDocumentos,
    private val generadorId: GeneradorId,
) {
    data class Datos(
        val pacienteId: PersonaId,
        val especialidadId: EspecialidadId,
        val tipo: TipoPendiente,
        val titulo: String,
        val fechaHora: Instant? = null,
        val lugar: String? = null,
        val notas: String? = null,
        val documentoOrigenId: DocumentoId? = null,
    )

    suspend operator fun invoke(actor: Actor, datos: Datos): Resultado<Pendiente> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        if (datos.titulo.isBlank()) return Resultado.Fallo(ErrorDominio.CampoObligatorio(Campo.TITULO))
        personas.errorSiNoEsPaciente(datos.pacienteId)?.let { return Resultado.Fallo(it) }
        if (especialidades.observar(datos.especialidadId).first() == null) {
            return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD))
        }
        if (datos.documentoOrigenId != null) {
            val origen = documentos.obtenerVisible(actor, datos.documentoOrigenId)
                ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO))
            if (origen.pacienteId != datos.pacienteId) {
                return Resultado.Fallo(ErrorDominio.DocumentoDeOtroPaciente)
            }
        }

        val pendiente = Pendiente(
            id = PendienteId(generadorId.nuevo()),
            pacienteId = datos.pacienteId,
            especialidadId = datos.especialidadId,
            tipo = datos.tipo,
            titulo = datos.titulo.trim(),
            fechaHora = datos.fechaHora,
            lugar = datos.lugar,
            notas = datos.notas,
            estado = EstadoPendiente.PENDIENTE,
            documentoOrigenId = datos.documentoOrigenId,
        )
        pendientes.guardar(pendiente)
        return Resultado.Exito(pendiente)
    }
}
