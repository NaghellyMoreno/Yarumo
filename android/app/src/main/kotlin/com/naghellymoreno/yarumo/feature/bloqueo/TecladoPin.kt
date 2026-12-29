package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.LogoYarumo

// Más que los 56 dp pedidos, para que sea fácil acertar.
private val AltoTecla = 64.dp

/** Pantalla para escribir un PIN: la comparten el bloqueo, la creación y el cambio. */
@Composable
internal fun EntradaPin(
    titulo: String,
    ayuda: String?,
    textoConfirmar: String,
    estado: EstadoPin,
    onDigito: (Int) -> Unit,
    onBorrar: () -> Unit,
    onConfirmar: () -> Unit,
    modifier: Modifier = Modifier,
    conLogo: Boolean = false,
    acciones: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        if (conLogo) LogoYarumo(112.dp)
        Text(
            text = titulo,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        if (ayuda != null) {
            Text(ayuda, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        IndicadorPin(estado.digitos, Modifier.padding(vertical = 8.dp))
        Avisos(estado)
        Teclas(estado.puedeEscribir, onDigito, onBorrar)
        BotonYarumo(
            texto = if (estado.ocupado) stringResource(R.string.pin_comprobando) else textoConfirmar,
            onClick = onConfirmar,
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 56.dp),
            habilitado = estado.puedeConfirmar,
        )
        acciones()
    }
}

/** El error o la espera se anuncian una vez; la cuenta regresiva no, para no interrumpir. */
@Composable
private fun Avisos(estado: EstadoPin) {
    val aviso = when {
        estado.esperaSegundos > 0 -> R.string.bloqueo_espera
        else -> estado.error?.texto
    }
    if (aviso != null) {
        Text(
            text = stringResource(aviso),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
    if (estado.esperaSegundos > 0) {
        Text(
            text = stringResource(
                R.string.bloqueo_espera_restante,
                estado.esperaSegundos / 60,
                estado.esperaSegundos % 60,
            ),
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

@Composable
private fun Teclas(habilitado: Boolean, onDigito: (Int) -> Unit, onBorrar: () -> Unit) {
    Column(
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        (1..9).chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                fila.forEach { TeclaDigito(it, habilitado, onDigito, Modifier.weight(1f)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.weight(1f))
            TeclaDigito(0, habilitado, onDigito, Modifier.weight(1f))
            TextButton(
                onClick = onBorrar,
                modifier = Modifier.weight(1f).heightIn(min = AltoTecla),
                enabled = habilitado,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Icon(painterResource(R.drawable.ic_borrar), stringResource(R.string.pin_borrar))
            }
        }
    }
}

/** Neutra: son diez teclas juntas y con color llenarían la pantalla. */
@Composable
private fun TeclaDigito(digito: Int, habilitado: Boolean, onDigito: (Int) -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = { onDigito(digito) },
        modifier = modifier.heightIn(min = AltoTecla),
        enabled = habilitado,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(digito.toString(), style = MaterialTheme.typography.headlineSmall)
    }
}
