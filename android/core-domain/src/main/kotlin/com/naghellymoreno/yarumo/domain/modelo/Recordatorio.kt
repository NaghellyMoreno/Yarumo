package com.naghellymoreno.yarumo.domain.modelo

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Cuándo se avisa. Con cualquiera activa se avisa también [A_LA_HORA]. */
enum class Antelacion { UN_DIA_ANTES, DOS_HORAS_ANTES, A_LA_HORA }

/** Lo que propone la app para un pendiente que agregó otro familiar. */
val RECORDATORIOS_POR_DEFECTO = setOf(Antelacion.UN_DIA_ANTES, Antelacion.DOS_HORAS_ANTES, Antelacion.A_LA_HORA)

/** Los recordatorios de un pendiente en este celular. No se sincronizan: cada familiar elige los suyos. */
data class Recordatorios(
    val pendienteId: PendienteId,
    /** Vacío si se quitaron. Es distinto de no haberlos configurado nunca. */
    val antelaciones: Set<Antelacion>,
    /** Los avisos hasta esta hora ya se mostraron, o habían pasado cuando se configuraron. */
    val atendidoHasta: Instant,
)

/** Recordatorios de un pendiente por hacer y con fecha: lo que hace falta para calcular sus avisos. */
data class RecordatoriosActivos(
    val recordatorios: Recordatorios,
    val fechaHora: Instant,
    val todoElDia: Boolean,
)

private val HORA_DIA_ANTERIOR: LocalTime = LocalTime.of(18, 0)
private val HORA_MISMO_DIA: LocalTime = LocalTime.of(7, 0)

/**
 * Hora del aviso, o `null` si no aplica. Un pendiente de todo el día avisa a las 18:00 del día anterior
 * y a las 7:00 del mismo día.
 */
fun Antelacion.momento(fechaHora: Instant, todoElDia: Boolean, zona: ZoneId): Instant? {
    val local = fechaHora.atZone(zona)
    return if (todoElDia) {
        val dia = local.toLocalDate()
        when (this) {
            Antelacion.UN_DIA_ANTES -> dia.minusDays(1).atTime(HORA_DIA_ANTERIOR).atZone(zona).toInstant()
            Antelacion.DOS_HORAS_ANTES -> null
            Antelacion.A_LA_HORA -> dia.atTime(HORA_MISMO_DIA).atZone(zona).toInstant()
        }
    } else {
        when (this) {
            Antelacion.UN_DIA_ANTES -> local.minusDays(1).toInstant()
            Antelacion.DOS_HORAS_ANTES -> local.minusHours(2).toInstant()
            Antelacion.A_LA_HORA -> fechaHora
        }
    }
}

/**
 * Lo que se puede elegir en la pantalla. [Antelacion.A_LA_HORA] acompaña siempre a las demás, así que
 * solo se ofrece si es lo único posible o si es lo único activo que falta por sonar.
 */
fun antelacionesElegibles(
    fechaHora: Instant,
    todoElDia: Boolean,
    activas: Set<Antelacion>,
    ahora: Instant,
    zona: ZoneId,
): List<Antelacion> {
    val futuras = Antelacion.entries.filter { it.momento(fechaHora, todoElDia, zona)?.isAfter(ahora) == true }
    val previas = futuras - Antelacion.A_LA_HORA
    val porSonar = activas.intersect(futuras.toSet())
    return if (previas.isEmpty() || porSonar == setOf(Antelacion.A_LA_HORA)) futuras else previas
}

/**
 * La fecha de un pendiente de todo el día se guarda al mediodía: así el día se conserva aunque la lea
 * un familiar que está en otro país de América o Europa.
 */
fun LocalDate.comoTodoElDia(zona: ZoneId): Instant = atTime(LocalTime.NOON).atZone(zona).toInstant()
