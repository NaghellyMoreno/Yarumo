package com.naghellymoreno.yarumo.domain.seguridad

import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Espera progresiva por errores seguidos. Nunca borra datos. */
class PoliticaIntentos(private val reloj: Reloj) {

    /** Cuenta un error más y, desde el quinto, empieza la espera que corresponde. */
    fun registrarFallo(estado: EstadoSeguridad): EstadoSeguridad {
        val intentos = estado.intentosFallidos + 1
        val duracion = esperaTras(intentos)
        return estado.copy(intentosFallidos = intentos, espera = duracion?.let(::empezar))
    }

    fun registrarAcierto(estado: EstadoSeguridad): EstadoSeguridad =
        estado.copy(intentosFallidos = 0, espera = null)

    /** Si el celular se reinició, la espera empieza de nuevo: no hay cómo saber cuánto pasó. */
    fun ajustarPorReinicio(estado: EstadoSeguridad): EstadoSeguridad {
        val espera = estado.espera ?: return estado
        return if (esDeEsteArranque(espera)) estado else estado.copy(espera = empezar(espera.duracion))
    }

    /** Lo que falta para poder intentar otra vez; cero si ya se puede. */
    fun restante(espera: Espera?): Duration = when {
        espera == null -> Duration.ZERO
        !esDeEsteArranque(espera) -> espera.duracion
        else -> (espera.fin - reloj.tiempoDesdeArranque()).coerceAtLeast(Duration.ZERO)
    }

    private fun empezar(duracion: Duration) =
        Espera(duracion, reloj.tiempoDesdeArranque() + duracion, reloj.marcaDeArranque())

    /** También revisa que no falte más que la espera completa, por si el celular no da la marca. */
    private fun esDeEsteArranque(espera: Espera): Boolean =
        espera.marcaDeArranque == reloj.marcaDeArranque() &&
            espera.fin - reloj.tiempoDesdeArranque() <= espera.duracion

    private fun esperaTras(intentos: Int): Duration? =
        if (intentos < INTENTOS_SIN_ESPERA) null else ESPERAS[(intentos - INTENTOS_SIN_ESPERA).coerceAtMost(ESPERAS.lastIndex)]

    private companion object {
        const val INTENTOS_SIN_ESPERA = 5
        val ESPERAS = listOf(30.seconds, 1.minutes, 5.minutes, 15.minutes)
    }
}
