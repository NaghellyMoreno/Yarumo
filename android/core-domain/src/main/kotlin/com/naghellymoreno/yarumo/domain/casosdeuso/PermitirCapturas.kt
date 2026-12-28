package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad

class PermitirCapturas(private val almacen: AlmacenSeguridad) {
    suspend operator fun invoke(permitir: Boolean) {
        almacen.actualizar { it.copy(permitirCapturas = permitir) }
    }
}
