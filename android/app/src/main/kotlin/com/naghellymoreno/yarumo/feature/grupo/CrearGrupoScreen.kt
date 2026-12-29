package com.naghellymoreno.yarumo.feature.grupo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.LogoYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

/** Primer uso, o aviso si no se pudo leer la base. Mientras carga no muestra nada. */
@Composable
internal fun CrearGrupoScreen(estado: GrupoViewModel.Estado, onNombre: (String) -> Unit, onCrear: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        when (estado) {
            GrupoViewModel.Estado.Cargando, GrupoViewModel.Estado.Listo -> Unit
            GrupoViewModel.Estado.NoSePudoLeer -> Text(
                text = stringResource(R.string.grupo_error_lectura),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            is GrupoViewModel.Estado.PedirNombre -> {
                LogoYarumo(96.dp)
                TituloPantalla(stringResource(R.string.grupo_titulo))
                Text(
                    text = stringResource(R.string.grupo_ayuda),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = estado.nombre,
                    onValueChange = onNombre,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.grupo_nombre)) },
                    isError = estado.error != null,
                    supportingText = estado.error?.let { { Text(stringResource(it)) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                )
                BotonYarumo(
                    texto = stringResource(R.string.grupo_crear),
                    onClick = onCrear,
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = !estado.ocupado,
                )
            }
        }
    }
}
