package com.naghellymoreno.yarumo.feature.recordatorios

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.naghellymoreno.yarumo.MainActivity
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lo que se tocó en la notificación. La app solo lo muestra: siempre falta confirmar allí. */
enum class AccionPendiente { VER, REALIZAR, REPROGRAMAR }

data class PendientePorAbrir(val id: PendienteId, val accion: AccionPendiente)

/** Guarda lo que pidió la notificación hasta que se desbloquee la app. */
class AbrirPendienteViewModel : ViewModel() {
    private val _solicitud = MutableStateFlow<PendientePorAbrir?>(null)
    val solicitud: StateFlow<PendientePorAbrir?> = _solicitud.asStateFlow()

    fun recibir(solicitud: PendientePorAbrir) {
        _solicitud.value = solicitud
    }

    fun alAbrir() {
        _solicitud.value = null
    }
}

private const val ACCION_ABRIR = "com.naghellymoreno.yarumo.ABRIR_PENDIENTE"
private const val ESQUEMA = "yarumo"

internal fun abrirApp(contexto: Context): Intent = Intent(contexto, MainActivity::class.java)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/** El id va en la dirección, para que Android distinga el intent de cada pendiente y de cada botón. */
internal fun abrirPendiente(contexto: Context, id: PendienteId, accion: AccionPendiente): Intent = abrirApp(contexto)
    .setAction(ACCION_ABRIR)
    .setData(Uri.fromParts(ESQUEMA, "${accion.name}/${id.valor}", null))

/** Otra app podría enviar este intent, pero solo lograría abrir una pantalla detrás del PIN. */
internal fun Intent.pendientePorAbrir(): PendientePorAbrir? {
    val direccion = data?.takeIf { action == ACCION_ABRIR && it.scheme == ESQUEMA } ?: return null
    // Al volver desde las apps recientes, Android entrega otra vez el mismo intent.
    if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    return leerPendientePorAbrir(direccion.schemeSpecificPart)
}

internal fun leerPendientePorAbrir(texto: String?): PendientePorAbrir? {
    val partes = texto?.split('/')?.takeIf { it.size == 2 } ?: return null
    val accion = AccionPendiente.entries.find { it.name == partes[0] } ?: return null
    val id = try {
        UUID.fromString(partes[1])
    } catch (_: IllegalArgumentException) {
        return null
    }
    return PendientePorAbrir(PendienteId(id), accion)
}
