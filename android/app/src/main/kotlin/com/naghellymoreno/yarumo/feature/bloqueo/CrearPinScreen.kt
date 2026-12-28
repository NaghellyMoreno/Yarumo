package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.BotonYarumo

@Composable
internal fun CrearPinScreen(viewModel: CrearPinViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    EntradaPin(
        titulo = stringResource(if (estado.confirmando) R.string.crear_pin_confirmar_titulo else R.string.crear_pin_titulo),
        ayuda = stringResource(if (estado.confirmando) R.string.crear_pin_confirmar_ayuda else R.string.crear_pin_ayuda),
        textoConfirmar = stringResource(if (estado.confirmando) R.string.crear_pin_guardar else R.string.accion_continuar),
        estado = estado.pin,
        onDigito = viewModel::agregarDigito,
        onBorrar = viewModel::borrarDigito,
        onConfirmar = viewModel::confirmar,
        conLogo = true,
    ) {
        if (estado.confirmando && !estado.pin.ocupado) {
            TextButton(onClick = { viewModel.volverAEmpezar() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.crear_pin_cambiar))
            }
        }
    }
}

@Composable
internal fun OfrecerHuellaScreen(viewModel: CrearPinViewModel = hiltViewModel()) {
    val actividad = LocalActivity.current as FragmentActivity
    var aviso by remember { mutableStateOf<Int?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_huella),
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.ofrecer_huella_titulo),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.ofrecer_huella_texto),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        aviso?.let { AvisoHuella(it) }
        BotonYarumo(
            texto = stringResource(R.string.ofrecer_huella_activar),
            onClick = {
                aviso = null
                actividad.pedirHuella(
                    titulo = R.string.huella_titulo_activar,
                    onExito = viewModel::activarHuella,
                    onError = { aviso = it },
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        )
        TextButton(onClick = viewModel::omitirHuella, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.ofrecer_huella_omitir))
        }
    }
}
