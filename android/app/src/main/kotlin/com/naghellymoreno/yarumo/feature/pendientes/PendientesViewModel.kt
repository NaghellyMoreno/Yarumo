package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.AgruparPendientes
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarEstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.GruposPendientes
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.dia
import com.naghellymoreno.yarumo.domain.modelo.ordenPorFecha
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pendientes del paciente elegido, en lista y en calendario (RF-06). */
@HiltViewModel
class PendientesViewModel @Inject constructor(
    private val almacen: AlmacenSesion,
    pendientes: RepositorioPendientes,
    especialidades: RepositorioEspecialidades,
    private val agrupar: AgruparPendientes,
    private val cambiarEstado: CambiarEstadoPendiente,
    private val reloj: Reloj,
) : ViewModel() {
    data class Estado(
        val hayPaciente: Boolean,
        val puedeEditar: Boolean,
        val hoy: LocalDate,
        val grupos: GruposPendientes,
        /** Los que faltan por hacer, para marcar el calendario. */
        val porDia: Map<LocalDate, List<Pendiente>>,
        /** Incluye las ocultas: conservan sus pendientes. */
        val especialidades: List<Especialidad>,
    )

    private val _filtro = MutableStateFlow(FiltroPendientes())
    val filtro: StateFlow<FiltroPendientes> = _filtro.asStateFlow()

    private val _error = MutableStateFlow<Int?>(null)

    @get:StringRes
    val error: StateFlow<Int?> = _error.asStateFlow()

    private val sesion = almacen.sesion.filterNotNull().distinctUntilChanged()

    /** `null` mientras se lee. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado?> = sesion.flatMapLatest { sesion ->
        val pacienteId = sesion.ultimoPacienteId
        combine(
            pacienteId?.let(pendientes::observarDelPaciente) ?: flowOf(emptyList()),
            especialidades.observarDelGrupo(sesion.grupoId),
            _filtro,
            cadaMinuto(),
        ) { lista, catalogo, filtro, _ ->
            val visibles = lista.filter(filtro::acepta)
            Estado(
                hayPaciente = pacienteId != null,
                puedeEditar = PoliticaAcceso.puedeEditar(sesion.rol),
                hoy = reloj.hoy(),
                grupos = agrupar(visibles),
                porDia = visibles.porDia(),
                especialidades = catalogo,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Los filtros de un paciente no tienen sentido en otro: podrían ocultar todo.
        viewModelScope.launch {
            sesion.map { it.ultimoPacienteId }.distinctUntilChanged().drop(1).collect { filtrar(FiltroPendientes()) }
        }
    }

    fun filtrar(filtro: FiltroPendientes) {
        _filtro.value = filtro
    }

    fun marcarRealizado(id: PendienteId) {
        _error.value = null
        viewModelScope.launch {
            val resultado = siSePuede {
                cambiarEstado(checkNotNull(almacen.sesion.first()).actor, id, EstadoPendiente.REALIZADO)
            }
            _error.value = when (resultado) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.error_guardar
            }
        }
    }

    private fun List<Pendiente>.porDia(): Map<LocalDate, List<Pendiente>> {
        val zona = reloj.zona()
        return filter { it.estado == EstadoPendiente.PENDIENTE && it.fechaHora != null }
            .sortedWith(ordenPorFecha(zona))
            .groupBy { checkNotNull(it.dia(zona)) }
    }
}
