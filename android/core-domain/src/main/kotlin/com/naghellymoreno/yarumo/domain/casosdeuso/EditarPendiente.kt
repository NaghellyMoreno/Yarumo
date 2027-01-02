package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import kotlinx.coroutines.flow.first

/** Cambia los datos de un pendiente. El paciente y el documento de origen se conservan. */
class EditarPendiente(
    private val pendientes: RepositorioPendientes,
    private val especialidades: RepositorioEspecialidades,
    private val actualizarRecordatorios: ActualizarRecordatorios,
    private val reloj: Reloj,
) {
    data class Datos(
        val especialidadId: EspecialidadId,
        val tipo: TipoPendiente,
        val titulo: String,
        val fechaHora: Instant?,
        val todoElDia: Boolean,
        val lugar: String?,
        val notas: String?,
        val estado: EstadoPendiente,
    )

    suspend operator fun invoke(actor: Actor, pendienteId: PendienteId, datos: Datos): Resultado<Pendiente> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val anterior = pendientes.observar(pendienteId).first()
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PENDIENTE))
        especialidades.errorEnPendiente(datos.titulo, datos.especialidadId)?.let { return Resultado.Fallo(it) }

        val nuevo = anterior.copy(
            especialidadId = datos.especialidadId,
            tipo = datos.tipo,
            titulo = datos.titulo.trim(),
            fechaHora = datos.fechaHora?.ajustada(datos.todoElDia, reloj.zona()),
            todoElDia = datos.todoElDia && datos.fechaHora != null,
            lugar = datos.lugar.recortadoONulo(),
            notas = datos.notas.recortadoONulo(),
            estado = datos.estado,
        )
        pendientes.guardar(nuevo)
        // Corregir el título o las notas no debe callar un aviso que está por salir.
        val cambiaronLosAvisos = nuevo.fechaHora != anterior.fechaHora ||
            nuevo.todoElDia != anterior.todoElDia || nuevo.estado != anterior.estado
        if (cambiaronLosAvisos) actualizarRecordatorios.alCambiar(pendienteId)
        return Resultado.Exito(nuevo)
    }
}
