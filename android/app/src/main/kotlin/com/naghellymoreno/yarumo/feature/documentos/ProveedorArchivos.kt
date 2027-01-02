package com.naghellymoreno.yarumo.feature.documentos

import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo

/**
 * FileProvider que informa bien el tipo de los documentos: sus archivos se llaman como su id, sin
 * extensión. Las carpetas que puede entregar están en `res/xml/rutas_archivos.xml`.
 */
class ProveedorArchivos : FileProvider() {
    override fun getType(uri: Uri): String? {
        // Primero decide FileProvider, que falla si la dirección apunta fuera de las carpetas permitidas.
        val tipo = super.getType(uri)
        if (tipo != TIPO_DESCONOCIDO) return tipo
        val nombre = query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            .use { if (it.moveToFirst()) it.getString(0) else null }
            ?: return tipo
        return FormatoArchivo.entries.find { nombre.endsWith(it.extension) }?.mime ?: tipo
    }

    private companion object {
        const val TIPO_DESCONOCIDO = "application/octet-stream"
    }
}

internal val FormatoArchivo.extension: String
    get() = when (this) {
        FormatoArchivo.PDF -> ".pdf"
        FormatoArchivo.JPEG -> ".jpg"
        FormatoArchivo.PNG -> ".png"
    }
