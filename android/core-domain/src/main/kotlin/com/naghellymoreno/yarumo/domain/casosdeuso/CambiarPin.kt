package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.Pin

/** Reemplaza el PIN. Exige el actual, y sus errores cuentan igual que en la pantalla de bloqueo. */
class CambiarPin(
    private val almacen: AlmacenSeguridad,
    private val hashPin: HashPin,
    private val verificarPin: VerificarPin,
) {
    suspend operator fun invoke(actual: String, nuevo: String): Resultado<Unit> {
        val pin = when (val resultado = Pin.nuevo(nuevo)) {
            is Resultado.Fallo -> return resultado
            is Resultado.Exito -> resultado.valor
        }
        val verificacion = verificarPin(actual)
        if (verificacion is Resultado.Fallo) return verificacion

        val protegido = hashPin.proteger(pin)
        almacen.actualizar { it.copy(pin = protegido) }
        return Resultado.Exito(Unit)
    }
}
