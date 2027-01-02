package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarEstadoPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarRecordatorios
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.antelacionesElegibles
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.feature.personas.nombreCompleto
import com.naghellymoreno.yarumo.feature.recordatorios.AccionPendiente
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un pendiente de cualquier paciente: la notificación puede ser de uno distinto al elegido. */
@HiltViewModel
class DetallePendienteViewModel @Inject constructor(
    private val argumentos: SavedStateHandle,
    private val almacen: AlmacenSesion,
    pendientes: RepositorioPendientes,
    personas: RepositorioPersonas,
    especialidades: RepositorioEspecialidades,
    recordatorios: RepositorioRecordatorios,
    private val cambiarEstado: CambiarEstadoPendiente,
    private val cambiarRecordatorios: CambiarRecordatorios,
    private val reloj: Reloj,
) : ViewModel() {
    sealed interface Estado {
        data object Cargando : Estado

        data object NoExiste : Estado

        data class Detalle(
            val pendiente: Pendiente,
            val paciente: String,
            val especialidad: String,
            val puedeEditar: Boolean,
            /** Lo que ya se eligió en este celular y lo que todavía se puede elegir. */
            val activas: Set<Antelacion>,
            val elegibles: List<Antelacion>,
        ) : Estado {
            val porHacer: Boolean get() = pendiente.estado == EstadoPendiente.PENDIENTE
        }
    }

    private val id = PendienteId(UUID.fromString(checkNotNull(argumentos.get<String>("pendienteId"))))

    private val _error = MutableStateFlow<Int?>(null)

    @get:StringRes
    val error: StateFlow<Int?> = _error.asStateFlow()

    /** El botón que se tocó en la notificación, hasta que la pantalla lo atienda. */
    val accion: StateFlow<String?> = argumentos.getStateFlow(ACCION, null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = almacen.sesion.filterNotNull().flatMapLatest { sesion ->
        combine(
            pendientes.observar(id),
            personas.observarDelGrupo(sesion.grupoId),
            especialidades.observarDelGrupo(sesion.grupoId),
            recordatorios.observar(id),
            cadaMinuto(),
        ) { pendiente, delGrupo, catalogo, suyos, _ ->
            if (pendiente == null) return@combine Estado.NoExiste
            val activas = suyos?.antelaciones.orEmpty()
            Estado.Detalle(
                pendiente = pendiente,
                paciente = delGrupo.find { it.id == pendiente.pacienteId }?.nombreCompleto.orEmpty(),
                especialidad = catalogo.find { it.id == pendiente.especialidadId }?.nombre.orEmpty(),
                puedeEditar = PoliticaAcceso.puedeEditar(sesion.rol),
                activas = activas,
                elegibles = pendiente.fechaHora?.let {
                    antelacionesElegibles(it, pendiente.todoElDia, activas, reloj.ahora(), reloj.zona())
                }.orEmpty(),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)

    fun alAtenderAccion() {
        argumentos[ACCION] = null
    }

    fun marcarRealizado() = guardar { cambiarEstado(actor(), id, EstadoPendiente.REALIZADO) }

    fun recordar(antelaciones: Set<Antelacion>) = guardar { cambiarRecordatorios(actor(), id, antelaciones) }

    private suspend fun actor() = checkNotNull(almacen.sesion.first()).actor

    private fun guardar(bloque: suspend () -> Resultado<*>) {
        _error.value = null
        viewModelScope.launch {
            _error.value = when (val resultado = siSePuede(bloque)) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.error_guardar
            }
        }
    }

    private companion object {
        /** Lleva el nombre de un [AccionPendiente]. */
        const val ACCION = "accion"
    }
}
