package com.naghellymoreno.yarumo.domain.seguridad

import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado

/** PIN escrito por el usuario. Vive solo en memoria y [toString] nunca lo muestra. */
class Pin private constructor(val digitos: String) {

    override fun toString(): String = "Pin(****)"

    companion object {
        const val MINIMO_DIGITOS = 4
        const val MAXIMO_DIGITOS = 6

        /** PIN nuevo: además del formato, rechaza los que son fáciles de adivinar. */
        fun nuevo(texto: String): Resultado<Pin> = when {
            !tieneFormato(texto) -> Resultado.Fallo(ErrorDominio.PinFormatoInvalido)
            esObvio(texto) -> Resultado.Fallo(ErrorDominio.PinObvio)
            else -> Resultado.Exito(Pin(texto))
        }

        /** PIN que se va a comparar con el guardado: solo revisa el formato. */
        fun escrito(texto: String): Resultado<Pin> =
            if (tieneFormato(texto)) Resultado.Exito(Pin(texto)) else Resultado.Fallo(ErrorDominio.PinFormatoInvalido)

        private fun tieneFormato(texto: String): Boolean =
            texto.length in MINIMO_DIGITOS..MAXIMO_DIGITOS && texto.all { it in '0'..'9' }

        /** Todos los dígitos iguales (1111) o seguidos hacia arriba o hacia abajo (1234, 7890, 4321). */
        private fun esObvio(texto: String): Boolean {
            val pasos = texto.zipWithNext { a, b -> (b - a + 10) % 10 }.distinct()
            return pasos.size == 1 && pasos.single() in PASOS_OBVIOS
        }

        // Diferencia entre dígitos vecinos, en módulo 10: igual, siguiente y anterior.
        private val PASOS_OBVIOS = setOf(0, 1, 9)
    }
}
