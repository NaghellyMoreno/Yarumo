package com.naghellymoreno.yarumo.feature.documentos

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import java.io.File
import kotlinx.coroutines.launch

/** De dónde sale un documento nuevo. Ninguna opción pide permisos de cámara ni de almacenamiento. */
class LanzadoresDocumento(
    val tomarFoto: () -> Unit,
    val elegirImagen: () -> Unit,
    val elegirPdf: () -> Unit,
)

/** [onElegido] recibe el id del documento nuevo y el origen, que es `null` si es de la cámara. */
@Composable
internal fun rememberLanzadores(
    viewModel: AgregarViewModel,
    onElegido: (DocumentoId, String?) -> Unit,
    onError: () -> Unit,
): LanzadoresDocumento {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val alElegir: (Uri?) -> Unit = { uri -> uri?.let { onElegido(viewModel.nuevoId(), it.toString()) } }

    val camara = rememberLauncherForActivityResult(TomarFoto) { tomada ->
        alcance.launch { viewModel.alCerrarCamara(tomada)?.let { onElegido(it, null) } }
    }
    val imagen = rememberLauncherForActivityResult(PickVisualMedia(), alElegir)
    val pdf = rememberLauncherForActivityResult(OpenDocument(), alElegir)

    fun abrir(lanzar: () -> Unit): Boolean = try {
        lanzar()
        true
    } catch (_: ActivityNotFoundException) {
        onError()
        false
    }

    return LanzadoresDocumento(
        tomarFoto = {
            alcance.launch {
                val captura = viewModel.nuevaCaptura()
                if (captura == null) {
                    onError()
                } else if (!abrir { camara.launch(contexto.uriDeCaptura(captura.ruta)) }) {
                    viewModel.alCerrarCamara(tomada = false)
                }
            }
        },
        elegirImagen = { abrir { imagen.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) } },
        elegirPdf = { abrir { pdf.launch(arrayOf("application/pdf")) } },
    )
}

private fun Context.uriDeCaptura(ruta: String): Uri =
    FileProvider.getUriForFile(this, "$packageName.archivos", File(ruta))

/** Da el permiso de escritura de forma explícita, sin depender de que Android lo agregue. */
private object TomarFoto : TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent = super.createIntent(context, input).apply {
        clipData = ClipData.newRawUri(null, input)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }
}
