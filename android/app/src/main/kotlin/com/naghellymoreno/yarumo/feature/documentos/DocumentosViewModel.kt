package com.naghellymoreno.yarumo.feature.documentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.modelo.Documento
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumento
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** Documentos del paciente elegido, del más reciente al más antiguo. */
@HiltViewModel
class DocumentosViewModel @Inject constructor(
    almacen: AlmacenSesion,
    documentos: RepositorioDocumentos,
    private val archivos: AlmacenArchivos,
) : ViewModel() {
    data class DocumentoResumen(
        val id: DocumentoId,
        val titulo: String,
        val tipo: String,
        val fecha: LocalDate?,
        val privado: Boolean,
        val formato: FormatoArchivo,
        val estado: EstadoProceso,
    )

    /** `null` mientras se lee. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val documentos: StateFlow<List<DocumentoResumen>?> = almacen.sesion.filterNotNull().distinctUntilChanged()
        .flatMapLatest { sesion ->
            val pacienteId = sesion.ultimoPacienteId ?: return@flatMapLatest flowOf(emptyList())
            combine(documentos.observarDelPaciente(pacienteId), documentos.observarTipos()) { lista, tipos ->
                lista.visiblesPara(sesion.rol).map { it.resumen(tipos) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    suspend fun miniatura(id: DocumentoId): String? = archivos.miniaturaSiSePuede(id)
}

internal fun List<Documento>.visiblesPara(rol: Rol): List<Documento> =
    filter { PoliticaAcceso.puedeVerRegistro(rol, it.metadatos.privado) }

internal fun Documento.resumen(tipos: List<TipoDocumento>) = DocumentosViewModel.DocumentoResumen(
    id = id,
    titulo = metadatos.titulo,
    tipo = tipos.find { it.id == metadatos.tipoId }?.nombre.orEmpty(),
    fecha = metadatos.fechaDocumento,
    privado = metadatos.privado,
    formato = formato,
    estado = estadoProceso,
)

internal suspend fun AlmacenArchivos.miniaturaSiSePuede(id: DocumentoId): String? =
    siSePuede { listOfNotNull(miniatura(id)) }?.firstOrNull()
