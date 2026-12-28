package com.naghellymoreno.yarumo.data.seguridad

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Elige las iteraciones de PBKDF2 para que verificar el PIN tarde unos 300 ms en este celular.
 *
 * Cada equipo se mide a sí mismo: un número fijo sería muy lento en uno de gama baja o muy débil en
 * uno rápido. [medir] ejecuta el hash con las iteraciones indicadas y devuelve cuánto tardó.
 */
internal class CalibradorIteraciones(private val medir: (iteraciones: Int) -> Duration) {

    fun calibrar(): Int {
        // Se descarta la primera medida: incluye cargar y compilar el código.
        medir(MUESTRA)
        // La más rápida es la menos afectada por otros procesos del celular.
        val muestra = List(MEDIDAS) { medir(MUESTRA) }.min()
        if (muestra <= Duration.ZERO) return MAXIMO
        return (MUESTRA * (OBJETIVO / muestra)).toLong().coerceIn(MINIMO.toLong(), MAXIMO.toLong()).toInt()
    }

    companion object {
        val OBJETIVO = 300.milliseconds

        /** Seguridad mínima, aunque en un celular muy lento tarde más de lo previsto. */
        const val MINIMO = 50_000
        const val MAXIMO = 2_000_000
        const val MUESTRA = 20_000
        const val MEDIDAS = 3
    }
}
