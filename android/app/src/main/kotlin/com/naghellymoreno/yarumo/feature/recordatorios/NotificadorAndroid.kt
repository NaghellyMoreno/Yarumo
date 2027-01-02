package com.naghellymoreno.yarumo.feature.recordatorios

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.soporte.Avisos
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** El aviso sin pendiente: el único posible antes del primer desbloqueo. */
interface AvisoGenerico {
    fun mostrarGenerico()

    fun retirarGenerico()
}

/**
 * Todas las notificaciones dicen lo mismo, también con el celular desbloqueado: qué pendiente es solo se ve
 * dentro de la app. Con la pantalla bloqueada tampoco salen los botones.
 */
class NotificadorAndroid @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : Avisos, AvisoGenerico {
    private val notificaciones get() = contexto.getSystemService(NotificationManager::class.java)

    override fun mostrar(pendienteId: PendienteId, yaEsHora: Boolean) {
        // Si el genérico ya sonó, este solo lo reemplaza.
        val yaSono = notificaciones.activeNotifications.any { it.tag == GENERICO }
        publicar(pendienteId.etiqueta, crear(pendienteId, yaEsHora, enSilencio = yaSono))
    }

    override fun retirar(pendienteId: PendienteId) = notificaciones.cancel(pendienteId.etiqueta, ID)

    override fun mostrarGenerico() = publicar(GENERICO, base().setContentIntent(actividad(abrirApp(contexto))).build())

    override fun retirarGenerico() = notificaciones.cancel(GENERICO, ID)

    internal fun crear(pendienteId: PendienteId, yaEsHora: Boolean, enSilencio: Boolean = false): Notification {
        fun abrir(accion: AccionPendiente) = actividad(abrirPendiente(contexto, pendienteId, accion))
        return base()
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(base().build())
            .setContentIntent(abrir(AccionPendiente.VER))
            .setSilent(enSilencio)
            .apply {
                if (yaEsHora) {
                    addAction(0, contexto.getString(R.string.aviso_ya_lo_hice), abrir(AccionPendiente.REALIZAR))
                    addAction(0, contexto.getString(R.string.pendiente_reprogramar), abrir(AccionPendiente.REPROGRAMAR))
                }
            }
            .build()
    }

    private fun base() = NotificationCompat.Builder(contexto, CANAL)
        .setSmallIcon(R.drawable.ic_pendientes)
        .setContentTitle(contexto.getString(R.string.aviso_texto))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)

    private fun actividad(intento: Intent): PendingIntent = PendingIntent.getActivity(
        contexto, 0, intento, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Sin el permiso no muestra nada: la app lo advierte junto a los recordatorios. */
    @SuppressLint("MissingPermission")
    private fun publicar(etiqueta: String, notificacion: Notification) {
        if (!notificacionesPermitidas(contexto)) return
        notificaciones.createNotificationChannel(
            NotificationChannel(
                CANAL, contexto.getString(R.string.aviso_canal), NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = contexto.getString(R.string.aviso_canal_detalle) },
        )
        notificaciones.notify(etiqueta, ID, notificacion)
    }

    private val PendienteId.etiqueta get() = valor.toString()

    private companion object {
        const val CANAL = "recordatorios"
        const val GENERICO = "generico"
        const val ID = 1
    }
}

internal fun permisoNotificacionesConcedido(contexto: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

/** También es `false` si la persona apagó las notificaciones de la app en los ajustes del celular. */
internal fun notificacionesPermitidas(contexto: Context): Boolean = permisoNotificacionesConcedido(contexto) &&
    contexto.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
