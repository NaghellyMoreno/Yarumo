package com.naghellymoreno.yarumo.domain.seguridad

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Cuánto puede estar la app en segundo plano antes de bloquearse (RF-13). */
enum class TiempoBloqueo(val duracion: Duration) {
    INMEDIATO(Duration.ZERO),
    UN_MINUTO(1.minutes),
    CINCO_MINUTOS(5.minutes),
    QUINCE_MINUTOS(15.minutes),
}

/** Espera por intentos fallidos. [fin] se mide desde el arranque [marcaDeArranque] del celular. */
data class Espera(
    val duracion: Duration,
    val fin: Duration,
    val marcaDeArranque: Long,
)

data class EstadoSeguridad(
    /** `null` si todavía no se ha creado el PIN. */
    val pin: PinProtegido? = null,
    val huellaActiva: Boolean = false,
    val tiempoBloqueo: TiempoBloqueo = TiempoBloqueo.CINCO_MINUTOS,
    val permitirCapturas: Boolean = false,
    val intentosFallidos: Int = 0,
    val espera: Espera? = null,
)
