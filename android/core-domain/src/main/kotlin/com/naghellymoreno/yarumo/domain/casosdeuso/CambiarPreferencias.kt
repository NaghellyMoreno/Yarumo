package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias

/** Guarda las preferencias y vuelve a programar el próximo aviso: puede pasar a ser puntual o dejar de serlo. */
class CambiarPreferencias(
    private val almacen: AlmacenPreferencias,
    private val actualizarRecordatorios: ActualizarRecordatorios,
) {
    suspend operator fun invoke(cambio: (Preferencias) -> Preferencias): Preferencias =
        almacen.actualizar(cambio).also { actualizarRecordatorios() }
}
