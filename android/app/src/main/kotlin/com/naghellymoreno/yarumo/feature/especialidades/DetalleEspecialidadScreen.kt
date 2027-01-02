package com.naghellymoreno.yarumo.feature.especialidades

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.feature.documentos.FilaDocumento
import com.naghellymoreno.yarumo.feature.especialidades.DetalleEspecialidadViewModel.AntecedenteResumen
import com.naghellymoreno.yarumo.feature.personas.textoEdad
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private enum class Pestana(@param:StringRes val titulo: Int) {
    RESUMEN(R.string.especialidad_resumen),
    DOCUMENTOS(R.string.especialidad_documentos_titulo),
    PENDIENTES(R.string.pendientes_titulo),
    ANTECEDENTES(R.string.especialidad_antecedentes),
}

@Composable
fun DetalleEspecialidadScreen(
    onDocumento: (DocumentoId) -> Unit,
    viewModel: DetalleEspecialidadViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (val actual = estado) {
        DetalleEspecialidadViewModel.Estado.Cargando -> Unit
        DetalleEspecialidadViewModel.Estado.NoExiste -> Text(
            text = stringResource(R.string.error_especialidad_no_encontrada),
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        is DetalleEspecialidadViewModel.Estado.Detalle ->
            DetalleEspecialidadContenido(actual, viewModel::miniatura, onDocumento)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetalleEspecialidadContenido(
    detalle: DetalleEspecialidadViewModel.Estado.Detalle,
    miniatura: suspend (DocumentoId) -> String?,
    onDocumento: (DocumentoId) -> Unit,
) {
    var elegida by rememberSaveable { mutableStateOf(Pestana.RESUMEN) }
    Column(Modifier.fillMaxSize()) {
        TituloPantalla(detalle.nombre, Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp))
        // Se desplaza: con letra grande las cuatro no caben.
        PrimaryScrollableTabRow(selectedTabIndex = elegida.ordinal, edgePadding = 0.dp) {
            Pestana.entries.forEach { pestana ->
                Tab(
                    selected = pestana == elegida,
                    onClick = { elegida = pestana },
                    text = { Text(stringResource(pestana.titulo)) },
                )
            }
        }
        when (elegida) {
            Pestana.RESUMEN -> Lista(R.string.especialidad_resumen_proximamente, emptyList<Unit>(), { it }) {}
            Pestana.DOCUMENTOS -> Lista(
                vacio = if (detalle.hayPaciente) R.string.especialidad_sin_documentos else R.string.especialidad_sin_paciente,
                filas = detalle.documentos,
                clave = { it.id.valor },
            ) { FilaDocumento(it, miniatura, onDocumento) }
            Pestana.PENDIENTES -> Lista(
                vacio = if (detalle.hayPaciente) R.string.especialidad_sin_pendientes else R.string.especialidad_sin_paciente,
                filas = detalle.pendientes,
                clave = { it.id.valor },
            ) { FilaPendiente(it) }
            Pestana.ANTECEDENTES -> Lista(
                vacio = R.string.especialidad_sin_antecedentes,
                filas = detalle.antecedentes,
                clave = { it.id.valor },
            ) { FilaAntecedente(it) }
        }
    }
}

/** Las [filas] de una pestaña, o el texto [vacio] si no hay. */
@Composable
private fun <T> Lista(
    @StringRes vacio: Int,
    filas: List<T>,
    clave: (T) -> Any,
    fila: @Composable (T) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (filas.isEmpty()) {
            item {
                TarjetaYarumo {
                    Text(
                        text = stringResource(vacio),
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
        items(filas, key = { clave(it).toString() }) { fila(it) }
    }
}

@Composable
private fun FilaPendiente(pendiente: Pendiente) = Fila(
    titulo = pendiente.titulo,
    detalles = listOfNotNull(
        stringResource(
            R.string.persona_datos_unidos,
            stringResource(pendiente.tipo.texto),
            pendiente.fechaHora?.enTexto() ?: stringResource(R.string.documento_sin_fecha),
        ),
        pendiente.lugar,
    ),
)

@Composable
private fun FilaAntecedente(antecedente: AntecedenteResumen) = Fila(
    titulo = antecedente.condicion,
    detalles = listOfNotNull(
        antecedente.persona,
        antecedente.edadDiagnostico?.let { stringResource(R.string.antecedente_edad, textoEdad(it)) },
        if (antecedente.causaMuerte) stringResource(R.string.antecedente_causa_muerte) else null,
        if (antecedente.privado) stringResource(R.string.documento_privado) else null,
    ),
)

@Composable
private fun Fila(titulo: String, detalles: List<String>) {
    TarjetaYarumo {
        Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            detalles.forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@get:StringRes
private val TipoPendiente.texto: Int
    get() = when (this) {
        TipoPendiente.EXAMEN -> R.string.pendiente_examen
        TipoPendiente.CONSULTA -> R.string.pendiente_consulta
        TipoPendiente.CITA -> R.string.pendiente_cita
        TipoPendiente.PROCEDIMIENTO -> R.string.pendiente_procedimiento
        TipoPendiente.MEDICAMENTO_POR_RECLAMAR -> R.string.pendiente_medicamento
    }

private fun Instant.enTexto(): String = atZone(ZoneId.systemDefault()).format(
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.SHORT)
        .withLocale(Locale.forLanguageTag("es-CO")),
)
