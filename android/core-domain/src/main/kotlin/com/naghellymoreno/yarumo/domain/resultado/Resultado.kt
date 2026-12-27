package com.naghellymoreno.yarumo.domain.resultado

/** Resultado de un caso de uso. Las reglas incumplidas se devuelven, no se lanzan. */
sealed interface Resultado<out T> {
    data class Exito<out T>(val valor: T) : Resultado<T>

    data class Fallo(val error: ErrorDominio) : Resultado<Nothing>
}
