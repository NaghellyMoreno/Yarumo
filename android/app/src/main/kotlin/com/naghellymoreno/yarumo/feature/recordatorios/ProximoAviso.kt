package com.naghellymoreno.yarumo.feature.recordatorios

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/** La hora del próximo aviso, para cuando el celular se reinició y nadie lo ha desbloqueado. */
interface ProximoAviso {
    fun leer(): Instant?

    fun guardar(hora: Instant?)
}

/**
 * Va en el almacenamiento protegido del dispositivo, que se puede leer antes del primer desbloqueo porque no
 * depende del PIN del celular. Por eso guarda solo la hora: ni qué pendiente es ni de quién.
 */
class ProximoAvisoAndroid @Inject constructor(@ApplicationContext contexto: Context) : ProximoAviso {
    private val datos by lazy {
        contexto.createDeviceProtectedStorageContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
    }

    override fun leer(): Instant? =
        if (datos.contains(HORA)) Instant.ofEpochMilli(datos.getLong(HORA, 0)) else null

    // commit: el proceso del receptor puede terminar apenas responde.
    override fun guardar(hora: Instant?) = datos.edit(commit = true) {
        if (hora == null) remove(HORA) else putLong(HORA, hora.toEpochMilli())
    }

    private companion object {
        const val ARCHIVO = "proximo_aviso"
        const val HORA = "hora"
    }
}
