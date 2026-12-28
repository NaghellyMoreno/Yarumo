package com.naghellymoreno.yarumo.feature.ajustes

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.feature.ajustes.CambiarPinViewModel.Paso
import com.naghellymoreno.yarumo.feature.bloqueo.EntradaPin

@Composable
internal fun CambiarPinScreen(
    viewModel: CambiarPinViewModel,
    onCancelar: () -> Unit,
    onListo: () -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.paso) {
        if (estado.paso == Paso.LISTO) onListo()
    }

    val (titulo, ayuda) = when (estado.paso) {
        Paso.ACTUAL -> R.string.cambiar_pin_actual_titulo to R.string.cambiar_pin_actual_ayuda
        Paso.NUEVO -> R.string.cambiar_pin_nuevo_titulo to R.string.crear_pin_ayuda
        Paso.CONFIRMAR, Paso.LISTO -> R.string.crear_pin_confirmar_titulo to R.string.crear_pin_confirmar_ayuda
    }
    EntradaPin(
        titulo = stringResource(titulo),
        ayuda = stringResource(ayuda),
        textoConfirmar = stringResource(
            if (estado.paso == Paso.CONFIRMAR) R.string.crear_pin_guardar else R.string.accion_continuar,
        ),
        estado = estado.pin,
        onDigito = viewModel::agregarDigito,
        onBorrar = viewModel::borrarDigito,
        onConfirmar = viewModel::confirmar,
    ) {
        TextButton(onClick = onCancelar, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.accion_cancelar))
        }
    }
}
