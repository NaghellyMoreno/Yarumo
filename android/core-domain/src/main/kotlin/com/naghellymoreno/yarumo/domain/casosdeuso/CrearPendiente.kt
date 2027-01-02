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
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant

class CrearPendiente(
    private val pendientes: RepositorioPendientes,
    private val personas: RepositorioPersonas,
    private val especialidades: RepositorioEspecialidades,
    private val documentos: RepositorioDocumentos,
    private val generadorId: GeneradorId,
    private val reloj: Reloj,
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
        /** De [fechaHora] solo se usa el día. */
        val todoElDia: Boolean = false,
    )

    suspend operator fun invoke(actor: Actor, datos: Datos): Resultado<Pendiente> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        personas.errorSiNoEsPaciente(datos.pacienteId)?.let { return Resultado.Fallo(it) }
        especialidades.errorEnPendiente(datos.titulo, datos.especialidadId)?.let { return Resultado.Fallo(it) }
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
            fechaHora = datos.fechaHora?.ajustada(datos.todoElDia, reloj.zona()),
            lugar = datos.lugar.recortadoONulo(),
            notas = datos.notas.recortadoONulo(),
            estado = EstadoPendiente.PENDIENTE,
            documentoOrigenId = datos.documentoOrigenId,
            todoElDia = datos.todoElDia && datos.fechaHora != null,
        )
        pendientes.guardar(pendiente)
        return Resultado.Exito(pendiente)
    }
}
