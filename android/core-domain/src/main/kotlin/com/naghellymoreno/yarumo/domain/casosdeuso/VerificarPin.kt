package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import kotlin.time.Duration

/** Compara el PIN escrito con el guardado y lleva la cuenta de los errores seguidos. */
class VerificarPin(
    private val almacen: AlmacenSeguridad,
    private val hashPin: HashPin,
    private val politica: PoliticaIntentos,
) {
    suspend operator fun invoke(texto: String): Resultado<Unit> {
        val pin = when (val resultado = Pin.escrito(texto)) {
            is Resultado.Fallo -> return resultado
            is Resultado.Exito -> resultado.valor
        }

        // El intento se guarda como fallido antes de verificar: cerrar la app no lo borra.
        var restante = Duration.ZERO
        val estado = almacen.actualizar { actual ->
            val ajustado = politica.ajustarPorReinicio(actual)
            restante = politica.restante(ajustado.espera)
            if (restante > Duration.ZERO || ajustado.pin == null) ajustado else politica.registrarFallo(ajustado)
        }
        val guardado = estado.pin ?: return Resultado.Fallo(ErrorDominio.PinNoConfigurado)
        if (restante > Duration.ZERO) return Resultado.Fallo(ErrorDominio.EsperaPorIntentos(restante))

        if (hashPin.verificar(pin, guardado)) {
            almacen.actualizar(politica::registrarAcierto)
            return Resultado.Exito(Unit)
        }
        val espera = politica.restante(estado.espera)
        return Resultado.Fallo(
            if (espera > Duration.ZERO) ErrorDominio.EsperaPorIntentos(espera) else ErrorDominio.PinIncorrecto,
        )
    }
}
