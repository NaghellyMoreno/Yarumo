package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import kotlin.time.Duration

/** Cuánto falta para poder escribir el PIN. Si el celular se reinició, la espera empieza de nuevo. */
class ConsultarEspera(
    private val almacen: AlmacenSeguridad,
    private val politica: PoliticaIntentos,
) {
    suspend operator fun invoke(): Duration =
        politica.restante(almacen.actualizar(politica::ajustarPorReinicio).espera)
}
