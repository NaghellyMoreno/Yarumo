package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad

class DesactivarHuella(private val almacen: AlmacenSeguridad) {
    suspend operator fun invoke() {
        almacen.actualizar { it.copy(huellaActiva = false) }
    }
}
