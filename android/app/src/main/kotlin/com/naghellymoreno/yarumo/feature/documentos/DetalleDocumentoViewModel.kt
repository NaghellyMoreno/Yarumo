package com.naghellymoreno.yarumo.feature.documentos

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarMetadatosDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.CompartirDocumento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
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

/** Datos de un documento. Recibe solo su id, igual que el visor. */
@HiltViewModel
class DetalleDocumentoViewModel @Inject constructor(
    argumentos: SavedStateHandle,
    private val almacen: AlmacenSesion,
    private val documentos: RepositorioDocumentos,
    especialidades: RepositorioEspecialidades,
    private val archivos: AlmacenArchivos,
    private val actualizarMetadatos: ActualizarMetadatosDocumento,
    private val compartirDocumento: CompartirDocumento,
) : ViewModel() {
    sealed interface Estado {
        data object Cargando : Estado

        /** Tampoco existe para quien no puede ver un documento privado. */
        data object NoExiste : Estado

        data class Detalle(
            val documento: DocumentoResumen,
            val especialidad: String,
            val parteCuerpo: String?,
            /** A las que se puede cambiar. Vacía si el rol no permite editar. */
            val opciones: List<Especialidad>,
            @param:StringRes val error: Int? = null,
        ) : Estado
    }

    private val id = DocumentoId(UUID.fromString(checkNotNull(argumentos.get<String>("documentoId"))))
    private val error = MutableStateFlow<Int?>(null)

    private val _porCompartir = MutableStateFlow<CompartirDocumento.Archivo?>(null)

    /** El archivo que la pantalla debe entregar una sola vez a Android. */
    val porCompartir: StateFlow<CompartirDocumento.Archivo?> = _porCompartir.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = almacen.sesion.filterNotNull().flatMapLatest { sesion ->
        combine(
            documentos.observar(id),
            documentos.observarTipos(),
            especialidades.observarDelGrupo(sesion.grupoId),
            error,
        ) { documento, tipos, catalogo, error ->
            val visible = listOfNotNull(documento).visiblesPara(sesion.rol).firstOrNull()
                ?: return@combine Estado.NoExiste
            val actual = visible.metadatos.especialidadId
            Estado.Detalle(
                documento = visible.resumen(tipos),
                especialidad = catalogo.find { it.id == actual }?.nombre.orEmpty(),
                parteCuerpo = visible.metadatos.parteCuerpo,
                opciones = if (PoliticaAcceso.puedeEditar(sesion.rol)) {
                    catalogo.filter { it.activa && it.id != actual }
                } else {
                    emptyList()
                },
                error = error,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)

    fun cambiarEspecialidad(especialidadId: EspecialidadId) {
        viewModelScope.launch {
            val resultado = siSePuede {
                val metadatos = checkNotNull(documentos.observar(id).first()).metadatos
                actualizarMetadatos(
                    checkNotNull(almacen.sesion.first()).actor,
                    id,
                    metadatos.copy(especialidadId = especialidadId),
                )
            }
            error.value = when (resultado) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.error_guardar
            }
        }
    }

    /** Se debe llamar solo después de que el usuario confirma. */
    fun compartir() {
        viewModelScope.launch {
            val resultado = siSePuede { compartirDocumento(checkNotNull(almacen.sesion.first()).actor, id) }
            error.value = when (resultado) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.compartir_error
            }
            _porCompartir.value = (resultado as? Resultado.Exito)?.valor
        }
    }

    fun alCompartir() {
        _porCompartir.value = null
    }

    suspend fun miniatura(id: DocumentoId): String? = archivos.miniaturaSiSePuede(id)
}
