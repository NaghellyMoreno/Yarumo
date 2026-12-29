package com.naghellymoreno.yarumo.domain.sesion

import kotlinx.coroutines.flow.Flow

/** Guarda la sesión en el celular. Si no se puede leer, falla: no simula un primer uso. */
interface AlmacenSesion {
    /** `null` solo antes de crear el grupo familiar. */
    val sesion: Flow<SesionLocal?>

    /** Aplica [cambio] de forma atómica y devuelve lo guardado. */
    suspend fun actualizar(cambio: (SesionLocal?) -> SesionLocal): SesionLocal
}
