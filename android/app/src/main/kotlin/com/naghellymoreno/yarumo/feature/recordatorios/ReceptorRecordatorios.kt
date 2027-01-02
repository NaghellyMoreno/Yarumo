package com.naghellymoreno.yarumo.feature.recordatorios

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Recibe la alarma y los avisos del sistema que obligan a reprogramarla. Funciona desde antes del primer
 * desbloqueo. Las pruebas lo crean con su propio [atender]; Android usa el constructor vacío.
 */
class ReceptorRecordatorios internal constructor(
    private val atender: suspend (Context) -> Unit,
) : BroadcastReceiver() {
    constructor() : this({ contexto ->
        EntryPointAccessors.fromApplication(contexto, Acceso::class.java).atenderRecordatorios()()
    })

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Acceso {
        fun atenderRecordatorios(): AtenderRecordatorios
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACCIONES) return
        // Es null cuando lo llama una prueba y no el sistema.
        val resultado: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Android da unos 10 segundos antes de cerrar la app.
                withTimeoutOrNull(MAXIMO_MS) { atender(context.applicationContext) }
            } finally {
                resultado?.finish()
            }
        }
    }

    internal companion object {
        const val ACCION_AVISAR = "com.naghellymoreno.yarumo.AVISAR"
        private const val MAXIMO_MS = 9_000L

        /** Las del sistema deben coincidir con las del manifiesto. */
        val ACCIONES_DEL_SISTEMA = setOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            // Cambia las 7:00 y las 18:00 de los pendientes de todo el día.
            Intent.ACTION_TIMEZONE_CHANGED,
            // Al actualizar la app, Android borra sus alarmas.
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
        private val ACCIONES = ACCIONES_DEL_SISTEMA + ACCION_AVISAR
    }
}
