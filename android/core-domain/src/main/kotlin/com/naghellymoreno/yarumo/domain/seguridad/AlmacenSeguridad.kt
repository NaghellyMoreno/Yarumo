package com.naghellymoreno.yarumo.domain.seguridad

import kotlinx.coroutines.flow.Flow

/**
 * Guarda la configuración del bloqueo en el celular.
 *
 * Si no se puede leer, falla con una excepción. Nunca devuelve un estado vacío en ese caso: la app
 * creería que no hay PIN y dejaría crear otro.
 */
interface AlmacenSeguridad {
    val estado: Flow<EstadoSeguridad>

    /** Aplica [cambio] de forma atómica y devuelve lo guardado. */
    suspend fun actualizar(cambio: (EstadoSeguridad) -> EstadoSeguridad): EstadoSeguridad
}
