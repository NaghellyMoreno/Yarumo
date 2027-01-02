package com.naghellymoreno.yarumo.feature.pendientes

import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente

/** Un grupo vacío no filtra. Los cancelados no se ven si no se piden. */
data class FiltroPendientes(
    val tipos: Set<TipoPendiente> = emptySet(),
    val especialidades: Set<EspecialidadId> = emptySet(),
    val conCancelados: Boolean = false,
) {
    fun acepta(pendiente: Pendiente): Boolean =
        (tipos.isEmpty() || pendiente.tipo in tipos) &&
            (especialidades.isEmpty() || pendiente.especialidadId in especialidades) &&
            (conCancelados || pendiente.estado != EstadoPendiente.CANCELADO)
}
