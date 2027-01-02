package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import kotlinx.coroutines.flow.first

/** Permite cualquier cambio entre estados, para poder corregir un error. */
class CambiarEstadoPendiente(
    private val pendientes: RepositorioPendientes,
    private val actualizarRecordatorios: ActualizarRecordatorios,
) {

    suspend operator fun invoke(
        actor: Actor,
        pendienteId: PendienteId,
        estado: EstadoPendiente,
    ): Resultado<Pendiente> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val pendiente = pendientes.observar(pendienteId).first()
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PENDIENTE))

        val actualizado = pendiente.copy(estado = estado)
        pendientes.guardar(actualizado)
        actualizarRecordatorios.alCambiar(pendienteId)
        return Resultado.Exito(actualizado)
    }
}
