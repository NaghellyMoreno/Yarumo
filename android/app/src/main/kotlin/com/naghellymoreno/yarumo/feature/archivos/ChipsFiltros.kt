package com.naghellymoreno.yarumo.feature.archivos

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.feature.personas.enTexto

/** Botón de filtros, atajo de imágenes diagnósticas y un chip por cada filtro activo. */
@Composable
internal fun ChipsFiltros(
    filtro: FiltroDocumentos,
    opciones: GaleriaViewModel.Opciones,
    onCambio: (FiltroDocumentos) -> Unit,
    onElegir: () -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistChip(
            onClick = onElegir,
            label = { Text(stringResource(R.string.galeria_filtros)) },
            modifier = Modifier.heightIn(min = 48.dp),
            leadingIcon = { Icon(painterResource(R.drawable.ic_filtros), contentDescription = null, Modifier.size(18.dp)) },
        )
        FilterChip(
            selected = filtro.soloImagenDiagnostica,
            onClick = { onCambio(filtro.copy(soloImagenDiagnostica = !filtro.soloImagenDiagnostica)) },
            label = { Text(stringResource(R.string.galeria_imagenes_diagnosticas)) },
            modifier = Modifier.heightIn(min = 48.dp),
        )
        opciones.tipos.filter { it.id in filtro.tipos }.forEach {
            Activo(it.nombre) { onCambio(filtro.copy(tipos = filtro.tipos - it.id)) }
        }
        opciones.especialidades.filter { it.id in filtro.especialidades }.forEach {
            Activo(it.nombre) { onCambio(filtro.copy(especialidades = filtro.especialidades - it.id)) }
        }
        filtro.partesCuerpo.forEach { Activo(it) { onCambio(filtro.copy(partesCuerpo = filtro.partesCuerpo - it)) } }
        filtro.desde?.let {
            Activo(stringResource(R.string.galeria_desde_fecha, it.enTexto())) { onCambio(filtro.copy(desde = null)) }
        }
        filtro.hasta?.let {
            Activo(stringResource(R.string.galeria_hasta_fecha, it.enTexto())) { onCambio(filtro.copy(hasta = null)) }
        }
    }
}

@Composable
private fun Activo(texto: String, onQuitar: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onQuitar,
        label = { Text(texto) },
        modifier = Modifier.heightIn(min = 48.dp),
        trailingIcon = {
            Icon(
                painterResource(R.drawable.ic_cerrar),
                contentDescription = stringResource(R.string.galeria_quitar_filtro),
                modifier = Modifier.size(18.dp),
            )
        },
    )
}
