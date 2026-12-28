package com.naghellymoreno.yarumo.data.soporte

import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class RelojSistema @Inject constructor() : Reloj {
    override fun ahora(): Instant = Instant.now()

    /** Lee la zona en cada llamada: el usuario puede cambiarla con la app abierta. */
    override fun hoy(): LocalDate = ahora().atZone(ZoneId.systemDefault()).toLocalDate()
}
