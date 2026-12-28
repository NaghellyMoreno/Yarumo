package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.naghellymoreno.yarumo.R

/**
 * Cubre [contenido] mientras la app está bloqueada. El contenido sigue existiendo, así que al
 * desbloquear se vuelve a la misma pantalla, pero no se dibuja ni lo lee TalkBack.
 */
@Composable
fun CapaBloqueo(control: ControlBloqueo, contenido: @Composable () -> Unit) {
    val estado by control.estado.collectAsState()
    val abierta = estado == EstadoBloqueo.DESBLOQUEADA
    // Antes del primer desbloqueo no se crea el contenido: no debe cargar datos.
    var yaSeAbrio by remember { mutableStateOf(false) }
    if (abierta) yaSeAbrio = true

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (yaSeAbrio) {
            Box(
                Modifier
                    // Consulta también el valor actual: al volver del segundo plano se dibuja un
                    // cuadro antes de que Compose reciba el cambio de estado.
                    .drawWithContent {
                        if (abierta && control.estado.value == EstadoBloqueo.DESBLOQUEADA) drawContent()
                    }
                    .then(if (abierta) Modifier else Modifier.clearAndSetSemantics {}),
            ) {
                contenido()
            }
        }
    }

    when (estado) {
        EstadoBloqueo.CARGANDO, EstadoBloqueo.DESBLOQUEADA -> Unit
        else -> {
            val actividad = LocalActivity.current
            // "Atrás" sale de la app; nunca cierra el bloqueo.
            PantallaSobreTodo(onAtras = { actividad?.moveTaskToBack(true) }) {
                when (estado) {
                    EstadoBloqueo.SIN_PIN -> CrearPinScreen()
                    EstadoBloqueo.OFRECER_HUELLA -> OfrecerHuellaScreen()
                    EstadoBloqueo.ERROR -> ErrorSeguridad()
                    else -> BloqueoScreen()
                }
            }
        }
    }
}

/**
 * Pantalla completa en su propia ventana: queda encima de los menús y diálogos que estuvieran
 * abiertos, y nunca permite capturas porque en ella se escribe el PIN.
 */
@Composable
internal fun PantallaSobreTodo(onAtras: () -> Unit, contenido: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onAtras,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            securePolicy = SecureFlagPolicy.SecureOn,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = contenido)
    }
}

@Composable
private fun ErrorSeguridad() {
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.bloqueo_error),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}
