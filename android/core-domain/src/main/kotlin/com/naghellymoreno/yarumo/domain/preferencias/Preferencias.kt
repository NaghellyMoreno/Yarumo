package com.naghellymoreno.yarumo.domain.preferencias

import kotlinx.coroutines.flow.Flow

/** Lo que cada persona elige en su celular. No se sincroniza ni tiene datos médicos. */
data class Preferencias(
    /** Poner recordatorios a los pendientes que lleguen de otros familiares. La usará T-33. */
    val recordarAjenos: Boolean = false,
    /** Usar alarmas exactas, si el celular lo permite. */
    val recordatoriosPuntuales: Boolean = false,
    /** Ya no mostrar la guía para que el fabricante del celular no detenga los recordatorios. */
    val ocultarGuiaFabricante: Boolean = false,
)

interface AlmacenPreferencias {
    val preferencias: Flow<Preferencias>

    /** Aplica [cambio] de forma atómica y devuelve lo guardado. */
    suspend fun actualizar(cambio: (Preferencias) -> Preferencias): Preferencias
}
