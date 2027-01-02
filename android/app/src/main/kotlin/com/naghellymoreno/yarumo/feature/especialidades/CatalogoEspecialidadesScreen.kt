package com.naghellymoreno.yarumo.feature.especialidades

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad.Direccion
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.ui.components.BotonDiscreto
import com.naghellymoreno.yarumo.ui.components.BotonYarumo
import com.naghellymoreno.yarumo.ui.components.InterruptorVisual
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla

@Composable
fun CatalogoEspecialidadesScreen(viewModel: CatalogoEspecialidadesViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (val actual = estado) {
        CatalogoEspecialidadesViewModel.Estado.Cargando -> Unit
        CatalogoEspecialidadesViewModel.Estado.SinPermiso -> Text(
            text = stringResource(R.string.catalogo_sin_permiso),
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        is CatalogoEspecialidadesViewModel.Estado.Catalogo -> {
            Catalogo(actual, viewModel::editar, viewModel::mover, viewModel::activar)
            actual.edicion?.let {
                DialogoNombre(it, viewModel::escribir, viewModel::guardarEdicion, viewModel::cancelarEdicion)
            }
        }
    }
}

@Composable
private fun Catalogo(
    catalogo: CatalogoEspecialidadesViewModel.Estado.Catalogo,
    onEditar: (Especialidad?) -> Unit,
    onMover: (EspecialidadId, Direccion) -> Unit,
    onActivar: (EspecialidadId, Boolean) -> Unit,
) {
    var porOcultar by remember { mutableStateOf<Especialidad?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TituloPantalla(stringResource(R.string.especialidades_gestionar))
            Text(
                text = stringResource(R.string.catalogo_ayuda),
                modifier = Modifier.padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            catalogo.error?.let {
                Text(
                    text = stringResource(it),
                    modifier = Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            BotonYarumo(stringResource(R.string.catalogo_agregar), { onEditar(null) }, Modifier.fillMaxWidth())
        }
        itemsIndexed(catalogo.especialidades, key = { _, it -> it.id.valor.toString() }) { indice, especialidad ->
            FilaCatalogo(
                especialidad = especialidad,
                puedeSubir = indice > 0,
                puedeBajar = indice < catalogo.especialidades.lastIndex,
                onEditar = { onEditar(especialidad) },
                onMover = { onMover(especialidad.id, it) },
                onActivar = { activa ->
                    if (!activa && (catalogo.documentos[especialidad.id] ?: 0) > 0) {
                        porOcultar = especialidad
                    } else {
                        onActivar(especialidad.id, activa)
                    }
                },
            )
        }
    }

    porOcultar?.let { especialidad ->
        AlertDialog(
            onDismissRequest = { porOcultar = null },
            title = { Text(stringResource(R.string.catalogo_ocultar_titulo, especialidad.nombre)) },
            text = {
                val cantidad = catalogo.documentos[especialidad.id] ?: 0
                Text(conteo(R.plurals.catalogo_ocultar_texto, cantidad))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        porOcultar = null
                        onActivar(especialidad.id, false)
                    },
                ) { Text(stringResource(R.string.catalogo_ocultar)) }
            },
            dismissButton = {
                TextButton(onClick = { porOcultar = null }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
}

@Composable
private fun FilaCatalogo(
    especialidad: Especialidad,
    puedeSubir: Boolean,
    puedeBajar: Boolean,
    onEditar: () -> Unit,
    onMover: (Direccion) -> Unit,
    onActivar: (Boolean) -> Unit,
) {
    TarjetaYarumo {
        // Toda la fila del nombre es el control: así TalkBack lee el nombre junto con su estado.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = especialidad.activa,
                    enabled = especialidad.id != ESPECIALIDAD_GENERAL,
                    role = Role.Switch,
                    onValueChange = onActivar,
                )
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(especialidad.nombre, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(
                        when {
                            especialidad.id == ESPECIALIDAD_GENERAL -> R.string.catalogo_siempre_visible
                            especialidad.activa -> R.string.catalogo_visible
                            else -> R.string.catalogo_oculta
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InterruptorVisual(especialidad.activa, habilitado = especialidad.id != ESPECIALIDAD_GENERAL)
        }
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMover(Direccion.ARRIBA) }, enabled = puedeSubir) {
                Icon(
                    painterResource(R.drawable.ic_subir),
                    contentDescription = stringResource(R.string.catalogo_subir, especialidad.nombre),
                )
            }
            IconButton(onClick = { onMover(Direccion.ABAJO) }, enabled = puedeBajar) {
                Icon(
                    painterResource(R.drawable.ic_bajar),
                    contentDescription = stringResource(R.string.catalogo_bajar, especialidad.nombre),
                )
            }
            BotonDiscreto(stringResource(R.string.catalogo_renombrar), onEditar)
        }
    }
}

@Composable
private fun DialogoNombre(
    edicion: CatalogoEspecialidadesViewModel.Edicion,
    onEscribir: (String) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                stringResource(
                    if (edicion.id == null) R.string.catalogo_agregar else R.string.catalogo_renombrar_titulo,
                ),
            )
        },
        text = {
            OutlinedTextField(
                value = edicion.nombre,
                onValueChange = onEscribir,
                label = { Text(stringResource(R.string.catalogo_nombre)) },
                isError = edicion.error != null,
                supportingText = edicion.error?.let { { Text(stringResource(it)) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = onGuardar) { Text(stringResource(R.string.accion_guardar)) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}
