package com.naghellymoreno.yarumo.feature.visor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.FormatoArchivo
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.feature.documentos.visiblesPara
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn

/** Ubica el archivo original de un documento que el usuario puede ver. */
@HiltViewModel
class VisorViewModel @Inject constructor(
    argumentos: SavedStateHandle,
    almacen: AlmacenSesion,
    documentos: RepositorioDocumentos,
    archivos: AlmacenArchivos,
) : ViewModel() {
    sealed interface Estado {
        data object Cargando : Estado

        /** Tampoco existe para quien no puede ver un documento privado. */
        data object NoExiste : Estado

        /** El original no está en este celular. Descargarlo llega con T-34. */
        data object SinArchivo : Estado

        data class Listo(val titulo: String, val formato: FormatoArchivo, val ruta: String) : Estado
    }

    private val id = DocumentoId(UUID.fromString(checkNotNull(argumentos.get<String>("documentoId"))))

    val estado: StateFlow<Estado> = combine(
        almacen.sesion.filterNotNull(),
        documentos.observar(id),
    ) { sesion, documento ->
        val visible = listOfNotNull(documento).visiblesPara(sesion.rol).firstOrNull()
            ?: return@combine Estado.NoExiste
        val ruta = archivos.original(id) ?: return@combine Estado.SinArchivo
        Estado.Listo(visible.metadatos.titulo, visible.formato, ruta)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)
}
