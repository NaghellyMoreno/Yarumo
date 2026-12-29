package com.naghellymoreno.yarumo.feature.documentos

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AgregarHoja(lanzadores: LanzadoresDocumento, onCerrar: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onCerrar) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                text = stringResource(R.string.agregar_titulo),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            FilaOrigen(R.drawable.ic_camara, R.string.agregar_tomar_foto) {
                onCerrar()
                lanzadores.tomarFoto()
            }
            FilaOrigen(R.drawable.ic_imagen, R.string.agregar_elegir_imagen) {
                onCerrar()
                lanzadores.elegirImagen()
            }
            FilaOrigen(R.drawable.ic_pdf, R.string.agregar_elegir_pdf) {
                onCerrar()
                lanzadores.elegirPdf()
            }
        }
    }
}

@Composable
private fun FilaOrigen(@DrawableRes icono: Int, @StringRes texto: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icono), contentDescription = null)
        Text(stringResource(texto), style = MaterialTheme.typography.bodyLarge)
    }
}
