package com.naghellymoreno.yarumo.domain.soporte

import java.util.UUID

/** Genera las claves en el cliente. La implementación debe usar UUID v7 (sección 7). */
interface GeneradorId {
    fun nuevo(): UUID
}
