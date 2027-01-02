package com.naghellymoreno.yarumo.domain.sesion

import com.naghellymoreno.yarumo.domain.modelo.Rol
import kotlinx.coroutines.flow.Flow

/**
 * De dónde sale el rol de quien usa el celular. Hasta que exista el inicio de sesión (T-32) es
 * siempre administrador; solo las compilaciones de prueba pueden elegir otro.
 */
interface FuenteRol {
    val rol: Flow<Rol>
}
