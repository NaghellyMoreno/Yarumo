package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.GruposPendientes
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.dia
import com.naghellymoreno.yarumo.domain.modelo.estaVencido
import com.naghellymoreno.yarumo.domain.modelo.ordenPorFecha
import com.naghellymoreno.yarumo.domain.soporte.Reloj

/** Reparte los pendientes según la hora actual. Uno de hoy cuya hora ya pasó está vencido. */
class AgruparPendientes(private val reloj: Reloj) {
    operator fun invoke(pendientes: List<Pendiente>): GruposPendientes {
        val ahora = reloj.ahora()
        val zona = reloj.zona()
        val porEstado = pendientes.sortedWith(ordenPorFecha(zona)).groupBy { it.estado }
        val (vencidos, vigentes) = porEstado[EstadoPendiente.PENDIENTE].orEmpty().partition { it.estaVencido(ahora, zona) }
        val (hoy, proximos) = vigentes.partition { it.dia(zona) == reloj.hoy() }
        return GruposPendientes(
            vencidos = vencidos,
            hoy = hoy,
            proximos = proximos,
            realizados = porEstado[EstadoPendiente.REALIZADO].orEmpty().recientesPrimero(),
            cancelados = porEstado[EstadoPendiente.CANCELADO].orEmpty().recientesPrimero(),
        )
    }

    private fun List<Pendiente>.recientesPrimero() = sortedWith(compareByDescending(nullsFirst()) { it.fechaHora })
}
