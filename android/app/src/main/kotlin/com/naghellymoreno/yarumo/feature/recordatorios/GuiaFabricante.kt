package com.naghellymoreno.yarumo.feature.recordatorios

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Fabricantes que detienen las apps en segundo plano, también sus alarmas y su arranque tras reiniciar. */
internal enum class Fabricante(@param:StringRes val pasos: Int) {
    XIAOMI(R.string.guia_pasos_xiaomi),
    OTRO(R.string.guia_pasos_otro),
}

/** `null` si el fabricante no suele limitar las apps: no hay nada que explicar. */
internal fun fabricanteQueLimita(nombre: String): Fabricante? = when (nombre.trim().lowercase(Locale.ROOT)) {
    "xiaomi", "redmi", "poco" -> Fabricante.XIAOMI
    "huawei", "honor", "oppo", "realme", "oneplus", "vivo", "iqoo", "samsung", "tecno", "infinix", "itel", "meizu",
    "asus",
    -> Fabricante.OTRO
    else -> null
}

@HiltViewModel
class GuiaFabricanteViewModel @Inject constructor(private val almacen: AlmacenPreferencias) : ViewModel() {
    /** `false` mientras se lee y después de elegir "No volver a mostrar". */
    val disponible: StateFlow<Boolean> = almacen.preferencias.map { !it.ocultarGuiaFabricante }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun noVolverAMostrar() {
        viewModelScope.launch { siSePuede { almacen.actualizar { it.copy(ocultarGuiaFabricante = true) } } }
    }
}

@Composable
internal fun GuiaFabricanteDialogo(fabricante: Fabricante, onNoVolver: () -> Unit, onDespues: () -> Unit) {
    val contexto = LocalContext.current
    AlertDialog(
        onDismissRequest = onDespues,
        title = { Text(stringResource(R.string.guia_titulo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.guia_texto))
                Text(stringResource(fabricante.pasos))
                if (fabricante == Fabricante.XIAOMI) {
                    BotonDiscreto(
                        stringResource(R.string.guia_abrir_inicio), { contexto.abrirInicioAutomatico() }, Modifier.fillMaxWidth(),
                    )
                }
                BotonDiscreto(
                    stringResource(R.string.guia_abrir_app), { contexto.abrirInformacionDeLaApp() }, Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = onNoVolver) { Text(stringResource(R.string.guia_no_volver)) } },
        dismissButton = { TextButton(onClick = onDespues) { Text(stringResource(R.string.guia_despues)) } },
    )
}

/** No es una pantalla documentada de Xiaomi: si cambia, se abre la información de la app. */
private fun Context.abrirInicioAutomatico() {
    val lista = Intent().setComponent(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
    )
    if (!abrirAjuste(lista)) abrirInformacionDeLaApp()
}

private fun Context.abrirInformacionDeLaApp() {
    abrirAjuste(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}

/** Devuelve `false` si el celular no tiene esa pantalla o no deja abrirla. */
internal fun Context.abrirAjuste(intento: Intent): Boolean = try {
    startActivity(intento)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
