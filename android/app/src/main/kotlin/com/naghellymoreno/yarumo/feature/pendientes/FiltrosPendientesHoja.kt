package com.naghellymoreno.yarumo.feature.pendientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.GrupoFiltro
import com.naghellymoreno.yarumo.ui.components.Interruptor
import com.naghellymoreno.yarumo.ui.components.alternar

/** Los cambios se aplican al tocarlos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FiltrosPendientesHoja(
    filtro: FiltroPendientes,
    especialidades: List<Especialidad>,
    onCambio: (FiltroPendientes) -> Unit,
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
            GrupoFiltro(
                R.string.documento_tipo, TipoPendiente.entries, { stringResource(it.texto) }, { it in filtro.tipos },
            ) { onCambio(filtro.copy(tipos = filtro.tipos.alternar(it))) }
            GrupoFiltro(
                R.string.documento_especialidad, especialidades, { it.nombre }, { it.id in filtro.especialidades },
            ) { onCambio(filtro.copy(especialidades = filtro.especialidades.alternar(it.id))) }
            Interruptor(
                titulo = R.string.pendientes_ver_cancelados,
                detalle = null,
                activo = filtro.conCancelados,
                habilitado = true,
                onCambio = { onCambio(filtro.copy(conCancelados = it)) },
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
            BotonYarumo(stringResource(R.string.accion_aceptar), onCerrar, Modifier.fillMaxWidth())
            BotonDiscreto(
                stringResource(R.string.galeria_quitar_filtros), { onCambio(FiltroPendientes()) }, Modifier.fillMaxWidth(),
            )
        }
    }
}
