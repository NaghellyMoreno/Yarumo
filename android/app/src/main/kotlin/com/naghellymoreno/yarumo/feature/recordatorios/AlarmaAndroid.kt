package com.naghellymoreno.yarumo.feature.recordatorios

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.soporte.Alarma
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Provider
import kotlinx.coroutines.flow.first

/** Si el celular deja usar alarmas exactas. Se puede conceder o revocar en cualquier momento. */
fun interface PermisoAlarmasExactas {
    fun concedido(): Boolean
}

class PermisoAlarmasExactasAndroid @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : PermisoAlarmasExactas {
    /** Antes de Android 12 no hacía falta permiso. */
    override fun concedido(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        contexto.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
}

/** Programa sin leer nada cifrado, para usarla antes del primer desbloqueo. */
fun interface AlarmaSinDesbloquear {
    fun programarInexacta(hora: Instant)
}

/**
 * Programa siempre una alarma inexacta, que no pide permisos y suena aunque el celular esté en reposo. Con
 * "Recordatorios puntuales" agrega una exacta a la misma hora. La inexacta queda de respaldo: al revocar el
 * permiso, Android borra las exactas y cierra la app sin avisarle.
 */
class AlarmaAndroid @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
    private val proximoAviso: ProximoAviso,
    private val permiso: PermisoAlarmasExactas,
    // Provider: antes del primer desbloqueo no se puede leer.
    private val preferencias: Provider<AlmacenPreferencias>,
) : Alarma, AlarmaSinDesbloquear {
    private val alarmas get() = contexto.getSystemService(AlarmManager::class.java)

    override suspend fun programar(hora: Instant?) {
        proximoAviso.guardar(hora)
        alarmas.cancel(intento(EXACTA))
        if (hora == null) {
            alarmas.cancel(intento(INEXACTA))
            return
        }
        programarInexacta(hora)
        if (preferencias.get().preferencias.first().recordatoriosPuntuales && permiso.concedido()) {
            try {
                alarmas.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, hora.toEpochMilli(), intento(EXACTA))
            } catch (_: SecurityException) {
                // Lo revocaron justo ahora: queda la inexacta.
            }
        }
    }

    /** Reemplaza la que hubiera. */
    override fun programarInexacta(hora: Instant) =
        alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, hora.toEpochMilli(), intento(INEXACTA))

    /** Sin datos: al sonar, lo que toca avisar se lee de la base. */
    private fun intento(cual: Int): PendingIntent = PendingIntent.getBroadcast(
        contexto,
        cual,
        Intent(contexto, ReceptorRecordatorios::class.java).setAction(ReceptorRecordatorios.ACCION_AVISAR),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val INEXACTA = 1
        const val EXACTA = 2
    }
}
