package com.naghellymoreno.yarumo.domain.modelo

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** La lista de la pantalla Pendientes. Un pendiente está en un solo grupo. */
data class GruposPendientes(
    val vencidos: List<Pendiente> = emptyList(),
    val hoy: List<Pendiente> = emptyList(),
    /** Los que no tienen fecha van al final. */
    val proximos: List<Pendiente> = emptyList(),
    /** Del más reciente al más antiguo. */
    val realizados: List<Pendiente> = emptyList(),
    val cancelados: List<Pendiente> = emptyList(),
)

fun Pendiente.dia(zona: ZoneId): LocalDate? = fechaHora?.atZone(zona)?.toLocalDate()

/** Uno de todo el día vence cuando termina el día. */
fun Pendiente.estaVencido(ahora: Instant, zona: ZoneId): Boolean {
    val fecha = fechaHora ?: return false
    if (estado != EstadoPendiente.PENDIENTE) return false
    return if (todoElDia) fecha.atZone(zona).toLocalDate() < ahora.atZone(zona).toLocalDate() else fecha < ahora
}

/** Por día; dentro de cada día, primero los de todo el día. Los que no tienen fecha van al final. */
fun ordenPorFecha(zona: ZoneId): Comparator<Pendiente> =
    compareBy<Pendiente, LocalDate?>(nullsLast()) { it.dia(zona) }
        .thenByDescending { it.todoElDia }
        .thenBy(nullsLast()) { it.fechaHora }
