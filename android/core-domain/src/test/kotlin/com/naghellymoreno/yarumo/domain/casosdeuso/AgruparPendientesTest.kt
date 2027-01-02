package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.GruposPendientes
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** El reloj marca las 10:00 a. m. del 15 de junio en Bogotá (15:00 UTC). */
class AgruparPendientesTest {
    private val agrupar = AgruparPendientes(RelojFijo())

    private fun pendiente(numero: Long, fecha: String?, todoElDia: Boolean = false) =
        pendienteFicticio(numero, personaFicticia(1).id, fecha?.let(Instant::parse), todoElDia = todoElDia)

    private fun grupos(vararg lista: Pendiente): GruposPendientes = agrupar(lista.toList())

    @Test
    fun `separa vencidos, hoy y proximos en los limites del dia de Bogota`() {
        val ayer = pendiente(1, "2026-06-15T04:59:59Z")
        val haceUnInstante = pendiente(2, "2026-06-15T14:59:59Z")
        val ahora = pendiente(3, "2026-06-15T15:00:00Z")
        val ultimoDeHoy = pendiente(4, "2026-06-16T04:59:59Z")
        val medianoche = pendiente(5, "2026-06-16T05:00:00Z")
        assertEquals(
            GruposPendientes(
                vencidos = listOf(ayer, haceUnInstante), hoy = listOf(ahora, ultimoDeHoy), proximos = listOf(medianoche),
            ),
            grupos(medianoche, ultimoDeHoy, ahora, haceUnInstante, ayer),
        )
    }

    @Test
    fun `uno de todo el dia vence al dia siguiente y va primero en el suyo`() {
        val ayer = pendiente(1, "2026-06-14T17:00:00Z", todoElDia = true)
        val hoy = pendiente(2, "2026-06-15T12:00:00Z", todoElDia = true)
        val conHora = pendiente(3, "2026-06-15T16:00:00Z")
        val manana = pendiente(4, "2026-06-16T17:00:00Z", todoElDia = true)
        assertEquals(
            GruposPendientes(vencidos = listOf(ayer), hoy = listOf(hoy, conHora), proximos = listOf(manana)),
            grupos(manana, conHora, hoy, ayer),
        )
    }

    @Test
    fun `sin fecha va al final de proximos`() {
        val sinFecha = pendiente(1, null)
        val proximo = pendiente(2, "2026-08-01T15:00:00Z")
        assertEquals(listOf(proximo, sinFecha), grupos(sinFecha, proximo).proximos)
    }

    @Test
    fun `realizados y cancelados no cuentan como vencidos y van del mas reciente al mas antiguo`() {
        for (estado in listOf(EstadoPendiente.REALIZADO, EstadoPendiente.CANCELADO)) {
            val viejo = pendiente(1, "2026-01-01T15:00:00Z").copy(estado = estado)
            val reciente = pendiente(2, "2026-06-01T15:00:00Z").copy(estado = estado)
            val lista = listOf(reciente, viejo)
            assertEquals(
                if (estado == EstadoPendiente.REALIZADO) GruposPendientes(realizados = lista) else GruposPendientes(cancelados = lista),
                grupos(viejo, reciente),
            )
        }
    }
}
