package com.naghellymoreno.yarumo.domain.seguridad

import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlin.time.Duration

/** Cuándo se pide desbloquear la app (RF-13). */
class PoliticaBloqueo(private val reloj: Reloj) {

    /**
     * [enSegundoPlanoDesde] es el [Reloj.tiempoDesdeArranque] del momento en que la app salió de la
     * pantalla, o `null` en un arranque en frío, que siempre bloquea.
     */
    fun debeBloquear(enSegundoPlanoDesde: Duration?, tiempo: TiempoBloqueo): Boolean =
        enSegundoPlanoDesde == null ||
            reloj.tiempoDesdeArranque() - enSegundoPlanoDesde >= tiempo.duracion
}
