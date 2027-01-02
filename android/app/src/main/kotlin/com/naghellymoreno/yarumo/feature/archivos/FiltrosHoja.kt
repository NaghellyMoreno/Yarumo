package com.naghellymoreno.yarumo.feature.archivos

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.claveDeTexto
import com.naghellymoreno.yarumo.feature.personas.CampoFecha
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo

/** Los cambios se aplican al tocarlos: [cantidad] es lo que queda con los filtros actuales. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FiltrosHoja(
    filtro: FiltroDocumentos,
    opciones: GaleriaViewModel.Opciones,
    cantidad: Int?,
    onCambio: (FiltroDocumentos) -> Unit,
    onCerrar: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.galeria_filtros),
                modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            Grupo(R.string.documento_tipo, opciones.tipos, { it.nombre }, { it.id in filtro.tipos }) {
                onCambio(filtro.copy(tipos = filtro.tipos.alternar(it.id)))
            }
            Grupo(
                R.string.documento_especialidad, opciones.especialidades, { it.nombre },
                { it.id in filtro.especialidades },
            ) { onCambio(filtro.copy(especialidades = filtro.especialidades.alternar(it.id))) }
            Grupo(
                R.string.documento_parte_cuerpo, opciones.partesCuerpo, { it },
                { filtro.partesCuerpo.igualesA(it).isNotEmpty() },
            ) {
                val iguales = filtro.partesCuerpo.igualesA(it)
                val nuevas = if (iguales.isEmpty()) filtro.partesCuerpo + it else filtro.partesCuerpo - iguales
                onCambio(filtro.copy(partesCuerpo = nuevas))
            }
            val rangoAlReves = filtro.desde != null && filtro.hasta != null && filtro.desde!! > filtro.hasta!!
            CampoFecha(R.string.galeria_desde, filtro.desde, { onCambio(filtro.copy(desde = it)) })
            CampoFecha(
                R.string.galeria_hasta, filtro.hasta, { onCambio(filtro.copy(hasta = it)) },
                error = R.string.galeria_rango_al_reves.takeIf { rangoAlReves },
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
            BotonYarumo(
                texto = cantidad?.let { pluralStringResource(R.plurals.galeria_ver, it, it) }
                    ?: stringResource(R.string.accion_aceptar),
                onClick = onCerrar,
                modifier = Modifier.fillMaxWidth(),
            )
            BotonDiscreto(
                texto = stringResource(R.string.galeria_quitar_filtros),
                onClick = { onCambio(FiltroDocumentos(texto = filtro.texto)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun <T> Grupo(
    @StringRes titulo: Int,
    opciones: List<T>,
    nombre: (T) -> String,
    elegida: (T) -> Boolean,
    onAlternar: (T) -> Unit,
) {
    if (opciones.isEmpty()) return
    Text(
        text = stringResource(titulo),
        modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
    FlowRow(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach {
            FilterChip(
                selected = elegida(it),
                onClick = { onAlternar(it) },
                label = { Text(nombre(it)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

/** La forma que se muestra puede cambiar al agregar documentos: se compara sin tildes ni mayúsculas. */
private fun Set<String>.igualesA(parte: String): Set<String> =
    filter { it.claveDeTexto() == parte.claveDeTexto() }.toSet()

private fun <T> Set<T>.alternar(valor: T): Set<T> = if (valor in this) this - valor else this + valor
