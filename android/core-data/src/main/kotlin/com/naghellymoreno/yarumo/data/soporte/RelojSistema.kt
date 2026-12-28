package com.naghellymoreno.yarumo.data.soporte

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class RelojSistema internal constructor(private val leerMarcaDeArranque: () -> Long) : Reloj {

    /** Android cuenta los arranques del celular; si no da el dato, la marca es siempre 0. */
    @Inject
    constructor(@ApplicationContext contexto: Context) : this(
        leerMarcaDeArranque = {
            Settings.Global.getInt(contexto.contentResolver, Settings.Global.BOOT_COUNT, 0).toLong()
        },
    )

    override fun ahora(): Instant = Instant.now()

    /** Lee la zona en cada llamada: el usuario puede cambiarla con la app abierta. */
    override fun hoy(): LocalDate = ahora().atZone(ZoneId.systemDefault()).toLocalDate()

    override fun tiempoDesdeArranque(): Duration = SystemClock.elapsedRealtime().milliseconds

    override fun marcaDeArranque(): Long = leerMarcaDeArranque()
}
