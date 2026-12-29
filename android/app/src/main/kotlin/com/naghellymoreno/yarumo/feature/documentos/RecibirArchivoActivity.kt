package com.naghellymoreno.yarumo.feature.documentos

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.IntentCompat
import com.naghellymoreno.yarumo.MainActivity

/**
 * Recibe un archivo de "Compartir con" y lo pasa a [MainActivity], donde espera a que se desbloquee
 * la app. No tiene pantalla: así la app sigue siendo una sola, sin otra copia dentro de quien comparte.
 */
class RecibirArchivoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        if (intent.action == Intent.ACTION_SEND && uri != null) {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .setAction(ACCION_RECIBIR)
                    .setData(uri)
                    .addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    ),
            )
        }
        finish()
    }
}

private const val ACCION_RECIBIR = "com.naghellymoreno.yarumo.RECIBIR_ARCHIVO"

/**
 * Archivo que trae [this], o `null`. Solo acepta `content://` de otras apps: con una ruta `file://` o
 * del propio proveedor, otra app podría hacer que Yarumo abra sus archivos privados.
 */
internal fun Intent.archivoRecibido(paquete: String): String? {
    val uri = data?.takeIf { action == ACCION_RECIBIR } ?: return null
    // Al volver desde las apps recientes, Android entrega otra vez el mismo intent.
    if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    return uri.toString().takeIf { esDeOtraApp(uri.scheme, uri.authority, paquete) }
}

internal fun esDeOtraApp(esquema: String?, autoridad: String?, paquete: String): Boolean {
    // La autoridad puede llevar antes el usuario de Android: "10@com.ejemplo".
    val proveedor = autoridad?.substringAfterLast('@').orEmpty()
    return esquema == "content" && proveedor.isNotEmpty() &&
        proveedor != paquete && !proveedor.startsWith("$paquete.")
}
