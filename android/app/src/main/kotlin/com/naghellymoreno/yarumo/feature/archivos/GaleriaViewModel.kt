package com.naghellymoreno.yarumo.feature.archivos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.BuscarDocumentos
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarPartesCuerpo
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.feature.documentos.DocumentoResumen
import com.naghellymoreno.yarumo.feature.documentos.miniaturaSiSePuede
import com.naghellymoreno.yarumo.feature.documentos.resumen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Galería del paciente elegido, con filtros y búsqueda (RF-05). */
@HiltViewModel
class GaleriaViewModel @Inject constructor(
    almacen: AlmacenSesion,
    private val documentos: RepositorioDocumentos,
    private val especialidades: RepositorioEspecialidades,
    private val buscar: BuscarDocumentos,
    private val listarPartesCuerpo: ListarPartesCuerpo,
    private val archivos: AlmacenArchivos,
) : ViewModel() {
    /** Lo que se puede elegir en los filtros. Incluye las especialidades ocultas: conservan sus documentos. */
    data class Opciones(
        val tipos: List<TipoDocumento> = emptyList(),
        val especialidades: List<Especialidad> = emptyList(),
        val partesCuerpo: List<String> = emptyList(),
    )

    private val _filtro = MutableStateFlow(FiltroDocumentos())

    /** Cambia de inmediato, para que el buscador no pierda letras. */
    val filtro: StateFlow<FiltroDocumentos> = _filtro.asStateFlow()

    private val sesion = almacen.sesion.filterNotNull().distinctUntilChanged()

    /** `null` mientras se lee. Solo la búsqueda por texto espera a que se deje de escribir. */
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val resultados: StateFlow<List<DocumentoResumen>?> = combine(
        sesion,
        _filtro.map { it.texto }.distinctUntilChanged().debounce { if (it.isEmpty()) 0 else ESPERA_MS },
        _filtro.map { it.copy(texto = "") }.distinctUntilChanged(),
    ) { sesion, texto, demas -> sesion to demas.copy(texto = texto) }
        .flatMapLatest { (sesion, filtro) ->
            val pacienteId = sesion.ultimoPacienteId ?: return@flatMapLatest flowOf(emptyList())
            combine(buscar(sesion.actor, pacienteId, filtro), documentos.observarTipos()) { lista, tipos ->
                lista.map { it.resumen(tipos) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val opciones: StateFlow<Opciones> = sesion.flatMapLatest { sesion ->
        combine(
            documentos.observarTipos(),
            especialidades.observarDelGrupo(sesion.grupoId),
            partesDe(sesion),
            ::Opciones,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Opciones())

    private val rutas = mutableMapOf<DocumentoId, String>()

    init {
        // Los filtros de un paciente no tienen sentido en otro: podrían ocultar todo.
        viewModelScope.launch {
            sesion.map { it.ultimoPacienteId }.distinctUntilChanged().drop(1).collect { quitarFiltros() }
        }
    }

    fun filtrar(filtro: FiltroDocumentos) {
        _filtro.value = filtro
    }

    fun quitarFiltros() = filtrar(FiltroDocumentos())

    /** La que ya se pidió, para que no parpadee al volver a aparecer en la cuadrícula. */
    fun miniaturaConocida(id: DocumentoId): String? = rutas[id]

    suspend fun miniatura(id: DocumentoId): String? =
        archivos.miniaturaSiSePuede(id)?.also { rutas[id] = it }

    private fun partesDe(sesion: SesionLocal): Flow<List<String>> =
        sesion.ultimoPacienteId?.let { listarPartesCuerpo(sesion.actor, it) } ?: flowOf(emptyList())

    private companion object {
        const val ESPERA_MS = 250L
    }
}
