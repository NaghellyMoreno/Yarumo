package com.naghellymoreno.yarumo.data.soporte

import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.security.SecureRandom
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UUID versión 7 (RFC 9562): 48 bits de hora en milisegundos, 12 de contador y 62 aleatorios.
 *
 * El contador mantiene el orden dentro del mismo milisegundo. Si el reloj retrocede, se sigue
 * con la última hora usada, para que cada id sea mayor que el anterior.
 */
@Singleton
class GeneradorIdV7 @Inject constructor(private val reloj: Reloj) : GeneradorId {
    private val aleatorio = SecureRandom()
    private var milisegundos = 0L
    private var contador = 0

    @Synchronized
    override fun nuevo(): UUID {
        val ahora = reloj.ahora().toEpochMilli()
        if (ahora > milisegundos) {
            iniciarMilisegundo(ahora)
        } else if (++contador > CONTADOR_MAXIMO) {
            iniciarMilisegundo(milisegundos + 1)
        }
        val altos = (milisegundos shl 16) or VERSION_7 or contador.toLong()
        val bajos = (aleatorio.nextLong() ushr 2) or VARIANTE_RFC
        return UUID(altos, bajos)
    }

    /** Empieza en la mitad baja del contador, para dejarle espacio de crecer. */
    private fun iniciarMilisegundo(nuevo: Long) {
        milisegundos = nuevo
        contador = aleatorio.nextInt((CONTADOR_MAXIMO + 1) / 2)
    }

    private companion object {
        const val CONTADOR_MAXIMO = 0xFFF
        const val VERSION_7 = 0x7000L
        const val VARIANTE_RFC = Long.MIN_VALUE
    }
}
