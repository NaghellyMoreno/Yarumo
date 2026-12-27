package com.naghellymoreno.yarumo.domain.modelo

/** Estado visible de cada archivo, en el orden normal de avance (RF-03). */
enum class EstadoProceso {
    GUARDADO_LOCAL,
    SUBIENDO,
    EN_COLA_IA,
    PROCESANDO,
    POR_CONFIRMAR,
    LISTO,
    ERROR,
}
