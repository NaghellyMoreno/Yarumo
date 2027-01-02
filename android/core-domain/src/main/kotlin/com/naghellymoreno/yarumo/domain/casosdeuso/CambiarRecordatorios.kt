package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlinx.coroutines.flow.first

/**
 * Activa o quita los recordatorios de un pendiente en este celular. Basta con poder verlo: no cambian el
 * pendiente ni los avisos de los demás.
 */
class CambiarRecordatorios(
    private val pendientes: RepositorioPendientes,
    private val recordatorios: RepositorioRecordatorios,
    private val actualizarRecordatorios: ActualizarRecordatorios,
    private val reloj: Reloj,
) {
    suspend operator fun invoke(
        actor: Actor,
        pendienteId: PendienteId,
        antelaciones: Set<Antelacion>,
    ): Resultado<Recordatorios> {
        if (!PoliticaAcceso.puedeVer(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val pendiente = pendientes.observar(pendienteId).first()
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PENDIENTE))
        if (antelaciones.isNotEmpty() && pendiente.fechaHora == null) {
            return Resultado.Fallo(ErrorDominio.CampoObligatorio(Campo.FECHA_PENDIENTE))
        }
        val nuevos = Recordatorios(
            pendienteId = pendienteId,
            antelaciones = if (antelaciones.isEmpty()) antelaciones else antelaciones + Antelacion.A_LA_HORA,
            atendidoHasta = reloj.ahora(),
        )
        recordatorios.guardar(nuevos)
        actualizarRecordatorios()
        return Resultado.Exito(nuevos)
    }
}
