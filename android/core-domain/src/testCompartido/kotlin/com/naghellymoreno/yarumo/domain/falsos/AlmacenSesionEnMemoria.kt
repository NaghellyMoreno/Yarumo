package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import kotlinx.coroutines.flow.MutableStateFlow

class AlmacenSesionEnMemoria(inicial: SesionLocal? = null) : AlmacenSesion {
    override val sesion = MutableStateFlow(inicial)

    override suspend fun actualizar(cambio: (SesionLocal?) -> SesionLocal): SesionLocal =
        cambio(sesion.value).also { sesion.value = it }
}
