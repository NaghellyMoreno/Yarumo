package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad

/** Permite desbloquear con huella. Exige tener PIN, que siempre queda como respaldo. */
class ActivarHuella(private val almacen: AlmacenSeguridad) {
    suspend operator fun invoke(): Resultado<Unit> {
        val estado = almacen.actualizar { if (it.pin == null) it else it.copy(huellaActiva = true) }
        return if (estado.pin == null) Resultado.Fallo(ErrorDominio.PinNoConfigurado) else Resultado.Exito(Unit)
    }
}
