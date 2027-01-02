package com.naghellymoreno.yarumo.feature.especialidades

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarAntecedentesPorEspecialidad
import com.naghellymoreno.yarumo.domain.modelo.AntecedenteId
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.feature.documentos.DocumentosViewModel.DocumentoResumen
import com.naghellymoreno.yarumo.feature.documentos.miniaturaSiSePuede
import com.naghellymoreno.yarumo.feature.documentos.resumen
import com.naghellymoreno.yarumo.feature.documentos.visiblesPara
import com.naghellymoreno.yarumo.feature.personas.nombreCompleto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Lo que tiene el paciente elegido en una especialidad, y los antecedentes de la familia en ella. */
@HiltViewModel
class DetalleEspecialidadViewModel @Inject constructor(
    argumentos: SavedStateHandle,
    almacen: AlmacenSesion,
    especialidades: RepositorioEspecialidades,
    private val documentos: RepositorioDocumentos,
    private val pendientes: RepositorioPendientes,
    private val personas: RepositorioPersonas,
    private val listarAntecedentes: ListarAntecedentesPorEspecialidad,
    private val archivos: AlmacenArchivos,
) : ViewModel() {
    /** [persona] es de quién es: el grupo puede tener pacientes sin parentesco (T-60). */
    data class AntecedenteResumen(
        val id: AntecedenteId,
        val condicion: String,
        val persona: String,
        val edadDiagnostico: Int?,
        val causaMuerte: Boolean,
        val privado: Boolean,
    )

    sealed interface Estado {
        data object Cargando : Estado

        data object NoExiste : Estado

        data class Detalle(
            val nombre: String,
            val hayPaciente: Boolean,
            val documentos: List<DocumentoResumen>,
            val pendientes: List<Pendiente>,
            val antecedentes: List<AntecedenteResumen>,
        ) : Estado
    }

    private val id = EspecialidadId(UUID.fromString(checkNotNull(argumentos.get<String>("especialidadId"))))

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = almacen.sesion.filterNotNull().flatMapLatest { sesion ->
        combine(
            especialidades.observarDelGrupo(sesion.grupoId),
            documentosDe(sesion),
            pendientesDe(sesion),
            antecedentesDe(sesion),
        ) { catalogo, susDocumentos, susPendientes, antecedentes ->
            val especialidad = catalogo.find { it.id == id } ?: return@combine Estado.NoExiste
            Estado.Detalle(
                nombre = especialidad.nombre,
                hayPaciente = sesion.ultimoPacienteId != null,
                documentos = susDocumentos,
                pendientes = susPendientes,
                antecedentes = antecedentes,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)

    suspend fun miniatura(id: DocumentoId): String? = archivos.miniaturaSiSePuede(id)

    private fun documentosDe(sesion: SesionLocal): Flow<List<DocumentoResumen>> {
        val pacienteId = sesion.ultimoPacienteId ?: return flowOf(emptyList())
        return combine(documentos.observarDelPaciente(pacienteId), documentos.observarTipos()) { lista, tipos ->
            lista.visiblesPara(sesion.rol).filter { it.metadatos.especialidadId == id }.map { it.resumen(tipos) }
        }
    }

    private fun pendientesDe(sesion: SesionLocal): Flow<List<Pendiente>> {
        val pacienteId = sesion.ultimoPacienteId ?: return flowOf(emptyList())
        return pendientes.observarDelPaciente(pacienteId).map { lista ->
            lista.porHacer().filter { it.especialidadId == id }
        }
    }

    private fun antecedentesDe(sesion: SesionLocal): Flow<List<AntecedenteResumen>> = combine(
        listarAntecedentes(sesion.actor, sesion.grupoId, id),
        personas.observarDelGrupo(sesion.grupoId),
    ) { lista, delGrupo ->
        val nombres = delGrupo.associate { it.id to it.nombreCompleto }
        lista.map {
            AntecedenteResumen(
                id = it.id,
                condicion = it.condicion,
                persona = nombres[it.personaId].orEmpty(),
                edadDiagnostico = it.edadDiagnostico,
                causaMuerte = it.causaMuerte,
                privado = it.privado,
            )
        }
    }
}
