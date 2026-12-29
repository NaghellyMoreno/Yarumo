package com.naghellymoreno.yarumo.feature.personas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.ui.components.BotonYarumo

/** Hoja para elegir con quién se vincula [nombre], o para crear a esa persona en el momento. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ElegirPersona(
    nombre: String,
    comoPareja: Boolean,
    candidatas: List<PersonaResumen>,
    onElegir: (TipoVinculo, PersonaId) -> Unit,
    onCrear: (TipoVinculo) -> Unit,
    onCerrar: () -> Unit,
) {
    var adoptivo by rememberSaveable { mutableStateOf(false) }
    val tipo = when {
        comoPareja -> TipoVinculo.PAREJA
        adoptivo -> TipoVinculo.PROGENITOR_ADOPTIVO
        else -> TipoVinculo.PROGENITOR_BIOLOGICO
    }
    ModalBottomSheet(onDismissRequest = onCerrar) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    text = stringResource(
                        if (comoPareja) R.string.vinculo_elegir_pareja else R.string.vinculo_elegir_progenitor,
                        nombre,
                    ),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (!comoPareja) {
                    Column(Modifier.selectableGroup()) {
                        FilaRadio(stringResource(R.string.filiacion_biologica), !adoptivo) { adoptivo = false }
                        FilaRadio(stringResource(R.string.filiacion_adoptiva), adoptivo) { adoptivo = true }
                    }
                }
                BotonYarumo(
                    texto = stringResource(R.string.vinculo_crear_persona),
                    onClick = { onCrear(tipo) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
            items(candidatas, key = { it.id.valor.toString() }) { persona ->
                FilaPersona(persona, persona.descripcion(), onClick = { onElegir(tipo, persona.id) })
            }
        }
    }
}
