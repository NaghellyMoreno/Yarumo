package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto

@Composable
internal fun BloqueoScreen(viewModel: BloqueoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val actividad = LocalActivity.current as FragmentActivity
    var avisoHuella by remember { mutableStateOf<Int?>(null) }
    var olvidoPin by remember { mutableStateOf(false) }

    LifecycleStartEffect(viewModel) {
        viewModel.alMostrar()
        onStopOrDispose { viewModel.alOcultar() }
    }

    EntradaPin(
        titulo = stringResource(R.string.bloqueo_titulo),
        ayuda = null,
        textoConfirmar = stringResource(R.string.bloqueo_entrar),
        estado = estado.pin,
        onDigito = viewModel::agregarDigito,
        onBorrar = viewModel::borrarDigito,
        onConfirmar = viewModel::confirmar,
        conLogo = true,
    ) {
        if (estado.puedeUsarHuella) {
            OutlinedButton(
                onClick = {
                    avisoHuella = null
                    actividad.pedirHuella(
                        titulo = R.string.huella_titulo_desbloquear,
                        onExito = viewModel::desbloquearConHuella,
                        onError = { avisoHuella = it },
                    )
                },
                modifier = Modifier.heightIn(min = 56.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Icon(painterResource(R.drawable.ic_huella), contentDescription = null, Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.bloqueo_usar_huella))
            }
            avisoHuella?.let { AvisoHuella(it) }
        }
        BotonDiscreto(stringResource(R.string.bloqueo_olvide_pin), onClick = { olvidoPin = true })
    }

    if (olvidoPin) {
        AlertDialog(
            onDismissRequest = { olvidoPin = false },
            title = { Text(stringResource(R.string.bloqueo_olvide_pin)) },
            text = { Text(stringResource(R.string.bloqueo_olvide_pin_texto)) },
            confirmButton = {
                TextButton(onClick = { olvidoPin = false }) { Text(stringResource(R.string.accion_entendido)) }
            },
        )
    }
}

@Composable
internal fun AvisoHuella(texto: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(texto),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}
