package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo

class CambiarTiempoBloqueo(private val almacen: AlmacenSeguridad) {
    suspend operator fun invoke(tiempo: TiempoBloqueo) {
        almacen.actualizar { it.copy(tiempoBloqueo = tiempo) }
    }
}
