package com.naghellymoreno.yarumo.feature.documentos

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CompartirDocumento
import java.io.File

/** Sin esta confirmación no sale ningún archivo de la app. */
@Composable
internal fun ConfirmarCompartir(privado: Boolean, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.compartir_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.compartir_texto))
                if (privado) Text(stringResource(R.string.compartir_privado))
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(stringResource(R.string.compartir_continuar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}

/** Abre el selector de Android. La app que se elija puede leer solo este archivo, y por un rato. */
internal fun Context.compartir(archivo: CompartirDocumento.Archivo) =
    startActivity(Intent.createChooser(intentDeCompartir(archivo), null))

internal fun Context.intentDeCompartir(archivo: CompartirDocumento.Archivo): Intent {
    val uri = uriDeDocumento(archivo)
    return Intent(Intent.ACTION_SEND).apply {
        type = archivo.formato.mime
        putExtra(Intent.EXTRA_STREAM, uri)
        // El permiso temporal se da por el ClipData: nunca es de escritura ni permanente.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

private fun Context.uriDeDocumento(archivo: CompartirDocumento.Archivo): Uri = FileProvider.getUriForFile(
    this, "$packageName.archivos", File(archivo.ruta), nombreDeArchivo(archivo.titulo) + archivo.formato.extension,
)

/** El título, sin los signos que otros sistemas no aceptan en un nombre de archivo. */
internal fun nombreDeArchivo(titulo: String): String =
    titulo.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+"), " ").trim().take(80).trim().ifEmpty { "Documento" }
