package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.Pin

/** Crea el primer PIN. Si ya hay uno, falla: para reemplazarlo se usa [CambiarPin]. */
class ConfigurarPin(
    private val almacen: AlmacenSeguridad,
    private val hashPin: HashPin,
) {
    suspend operator fun invoke(texto: String): Resultado<Unit> {
        val pin = when (val resultado = Pin.nuevo(texto)) {
            is Resultado.Fallo -> return resultado
            is Resultado.Exito -> resultado.valor
        }
        val protegido = hashPin.proteger(pin)
        // Se comprueba dentro de la actualización para que dos llamadas a la vez no se pisen.
        val guardado = almacen.actualizar { if (it.pin == null) it.copy(pin = protegido) else it }
        return if (guardado.pin?.hash.contentEquals(protegido.hash)) {
            Resultado.Exito(Unit)
        } else {
            Resultado.Fallo(ErrorDominio.PinYaConfigurado)
        }
    }
}
