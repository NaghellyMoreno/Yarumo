package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.feature.personas.enTexto
import com.naghellymoreno.yarumo.ui.components.TarjetaYarumo
import com.naghellymoreno.yarumo.ui.components.TituloPantalla
import java.time.LocalDate
import java.time.YearMonth

private enum class Vista(@param:StringRes val titulo: Int) {
    LISTA(R.string.pendientes_lista),
    CALENDARIO(R.string.pendientes_calendario),
}

/** Lo que se puede hacer desde la lista. */
internal class AccionesPendientes(
    val onAbrir: (PendienteId) -> Unit,
    val onAgregar: () -> Unit,
    val onRealizado: (PendienteId) -> Unit,
    val onReprogramar: (PendienteId) -> Unit,
)

/** Pantalla 9: lista por fecha y calendario simple. */
@Composable
fun PendientesScreen(
    onAbrir: (PendienteId) -> Unit,
    onAgregar: () -> Unit,
    onReprogramar: (PendienteId) -> Unit,
    viewModel: PendientesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val actual = estado ?: return
    PendientesContenido(
        actual, filtro, error, viewModel::filtrar,
        AccionesPendientes(onAbrir, onAgregar, viewModel::marcarRealizado, onReprogramar),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PendientesContenido(
    estado: PendientesViewModel.Estado,
    filtro: FiltroPendientes,
    @StringRes error: Int?,
    onFiltro: (FiltroPendientes) -> Unit,
    acciones: AccionesPendientes,
) {
    var vista by rememberSaveable { mutableStateOf(Vista.LISTA) }
    var filtrando by rememberSaveable { mutableStateOf(false) }
    // Como texto, porque así se conservan al girar la pantalla.
    var mes by rememberSaveable { mutableStateOf(YearMonth.from(estado.hoy).toString()) }
    var dia by rememberSaveable { mutableStateOf(estado.hoy.toString()) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloPantalla(stringResource(R.string.pendientes_titulo), Modifier.padding(horizontal = 16.dp))
            if (!estado.hayPaciente) {
                Aviso(R.string.especialidad_sin_paciente, Modifier.padding(horizontal = 16.dp))
                return@Column
            }
            PrimaryTabRow(selectedTabIndex = vista.ordinal) {
                Vista.entries.forEach {
                    Tab(selected = it == vista, onClick = { vista = it }, text = { Text(stringResource(it.titulo)) })
                }
            }
            ChipsPendientes(filtro, estado, onFiltro) { filtrando = true }
            error?.let {
                Text(
                    text = stringResource(it),
                    modifier = Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                // Abajo deja libre el botón Agregar.
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (vista) {
                    Vista.LISTA -> lista(estado, filtro, acciones)
                    Vista.CALENDARIO -> {
                        val elegido = LocalDate.parse(dia)
                        item(key = "calendario") {
                            CalendarioMensual(
                                mes = YearMonth.parse(mes),
                                hoy = estado.hoy,
                                elegido = elegido,
                                pendientesEn = { estado.porDia[it]?.size ?: 0 },
                                onMes = { mes = it.toString() },
                                onDia = { dia = it.toString() },
                            )
                        }
                        item(key = "dia") { TituloGrupo(elegido.enTexto()) }
                        val delDia = estado.porDia[elegido].orEmpty()
                        if (delDia.isEmpty()) item(key = "vacio") { Aviso(R.string.calendario_dia_vacio) }
                        filas(delDia, estado, acciones, vencidos = estado.grupos.vencidos.map { it.id }.toSet())
                    }
                }
            }
        }
        if (estado.hayPaciente && estado.puedeEditar) {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.agregar_boton)) },
                icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null) },
                onClick = acciones.onAgregar,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }
    }

    if (filtrando) {
        FiltrosPendientesHoja(filtro, estado.especialidades, onFiltro, onCerrar = { filtrando = false })
    }
}

private fun LazyListScope.lista(
    estado: PendientesViewModel.Estado,
    filtro: FiltroPendientes,
    acciones: AccionesPendientes,
) {
    val grupos = with(estado.grupos) {
        listOf(
            R.string.pendientes_vencidos to vencidos,
            R.string.pendientes_hoy to hoy,
            R.string.pendientes_proximos to proximos,
            R.string.pendientes_realizados to realizados,
            R.string.pendientes_cancelados to cancelados,
        ).filter { it.second.isNotEmpty() }
    }
    if (grupos.isEmpty()) {
        item(key = "vacio") {
            Aviso(if (filtro == FiltroPendientes()) R.string.pendientes_vacio else R.string.pendientes_sin_resultados)
        }
    }
    grupos.forEach { (titulo, pendientes) ->
        item(key = titulo) { TituloGrupo(stringResource(titulo)) }
        val vencidos = if (titulo == R.string.pendientes_vencidos) pendientes.map { it.id }.toSet() else emptySet()
        filas(pendientes, estado, acciones, vencidos)
    }
}

private fun LazyListScope.filas(
    pendientes: List<Pendiente>,
    estado: PendientesViewModel.Estado,
    acciones: AccionesPendientes,
    vencidos: Set<PendienteId>,
) = items(pendientes, key = { it.id.valor.toString() }) { pendiente ->
    val conBotones = estado.puedeEditar && pendiente.id in vencidos
    FilaPendiente(
        pendiente = pendiente,
        especialidad = estado.especialidades.find { it.id == pendiente.especialidadId }?.nombre,
        onAbrir = { acciones.onAbrir(pendiente.id) },
        onRealizado = if (conBotones) ({ acciones.onRealizado(pendiente.id) }) else null,
        onReprogramar = if (conBotones) ({ acciones.onReprogramar(pendiente.id) }) else null,
    )
}

@Composable
private fun TituloGrupo(texto: String) {
    Text(
        text = texto,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun Aviso(@StringRes texto: Int, modifier: Modifier = Modifier) {
    TarjetaYarumo(modifier) {
        Text(
            text = stringResource(texto),
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun ChipsPendientes(
    filtro: FiltroPendientes,
    estado: PendientesViewModel.Estado,
    onCambio: (FiltroPendientes) -> Unit,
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
        filtro.tipos.sorted().forEach {
            Activo(stringResource(it.texto)) { onCambio(filtro.copy(tipos = filtro.tipos - it)) }
        }
        estado.especialidades.filter { it.id in filtro.especialidades }.forEach {
            Activo(it.nombre) { onCambio(filtro.copy(especialidades = filtro.especialidades - it.id)) }
        }
        if (filtro.conCancelados) {
            Activo(stringResource(R.string.pendientes_ver_cancelados)) { onCambio(filtro.copy(conCancelados = false)) }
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
