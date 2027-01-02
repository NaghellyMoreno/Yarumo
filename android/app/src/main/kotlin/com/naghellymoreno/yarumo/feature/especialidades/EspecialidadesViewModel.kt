package com.naghellymoreno.yarumo.feature.especialidades

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.feature.documentos.visiblesPara
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** Especialidades visibles del grupo, con lo que tiene en cada una el paciente elegido. */
@HiltViewModel
class EspecialidadesViewModel @Inject constructor(
    almacen: AlmacenSesion,
    especialidades: RepositorioEspecialidades,
    documentos: RepositorioDocumentos,
    pendientes: RepositorioPendientes,
) : ViewModel() {
    data class EspecialidadResumen(
        val id: EspecialidadId,
        val nombre: String,
        val documentos: Int,
        val pendientes: Int,
    )

    data class Estado(
        val especialidades: List<EspecialidadResumen>,
        val hayPaciente: Boolean,
        val puedeGestionar: Boolean,
    )

    /** `null` mientras se lee. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado?> = almacen.sesion.filterNotNull().flatMapLatest { sesion ->
        val pacienteId = sesion.ultimoPacienteId
        combine(
            especialidades.observarDelGrupo(sesion.grupoId),
            pacienteId?.let(documentos::observarDelPaciente) ?: flowOf(emptyList()),
            pacienteId?.let(pendientes::observarDelPaciente) ?: flowOf(emptyList()),
        ) { catalogo, susDocumentos, susPendientes ->
            val porDocumento = susDocumentos.visiblesPara(sesion.rol).groupingBy { it.metadatos.especialidadId }.eachCount()
            val porPendiente = susPendientes.porHacer().groupingBy { it.especialidadId }.eachCount()
            Estado(
                especialidades = catalogo.filter { it.activa }.map {
                    EspecialidadResumen(it.id, it.nombre, porDocumento[it.id] ?: 0, porPendiente[it.id] ?: 0)
                },
                hayPaciente = pacienteId != null,
                puedeGestionar = PoliticaAcceso.puedeGestionarCatalogo(sesion.rol),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Incluye los vencidos: siguen sin hacerse. */
internal fun List<Pendiente>.porHacer(): List<Pendiente> = filter { it.estado == EstadoPendiente.PENDIENTE }
