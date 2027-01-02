package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.RECORDATORIOS_POR_DEFECTO
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlinx.coroutines.flow.first

/**
 * Pone los recordatorios por defecto a los pendientes que agregaron otros, si la persona lo eligió en
 * Ajustes. La sincronización (T-33) debe llamarlo después de guardar los que llegan por primera vez.
 */
class RecordarPendientesRecibidos(
    private val preferencias: AlmacenPreferencias,
    private val recordatorios: RepositorioRecordatorios,
    private val actualizarRecordatorios: ActualizarRecordatorios,
    private val reloj: Reloj,
) {
    suspend operator fun invoke(recibidos: List<Pendiente>) {
        if (!preferencias.preferencias.first().recordarAjenos) return
        recibidos
            .filter { it.estado == EstadoPendiente.PENDIENTE && it.fechaHora != null }
            // Si ya se configuraron en este celular, también si se quitaron, manda esa elección.
            .filter { recordatorios.observar(it.id).first() == null }
            .forEach { recordatorios.guardar(Recordatorios(it.id, RECORDATORIOS_POR_DEFECTO, reloj.ahora())) }
        actualizarRecordatorios()
    }
}
