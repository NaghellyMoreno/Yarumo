package com.naghellymoreno.yarumo.feature.documentos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.naghellymoreno.yarumo.domain.casosdeuso.BuscarBorrador
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** Lo que pasa antes del formulario. Vive con la actividad y sobrevive si Android cierra el proceso. */
@HiltViewModel
class AgregarViewModel @Inject constructor(
    private val guardado: SavedStateHandle,
    private val ids: GeneradorId,
    private val archivos: AlmacenArchivos,
    private val buscarBorrador: BuscarBorrador,
) : ViewModel() {
    data class Captura(val id: DocumentoId, val ruta: String)

    /** Archivo de "Compartir con" que espera a que la app esté desbloqueada. */
    val recibido: StateFlow<String?> = guardado.getStateFlow(RECIBIDO, null)

    private var yaBusco = false

    fun recibir(uri: String) {
        guardado[RECIBIDO] = uri
    }

    fun alAbrirRecibido() {
        guardado[RECIBIDO] = null
    }

    fun nuevoId() = DocumentoId(ids.nuevo())

    /** Anota la foto en curso: Android puede cerrar la app mientras la cámara está abierta. */
    suspend fun nuevaCaptura(): Captura? = siSePuede {
        val id = nuevoId()
        Captura(id, archivos.nuevaCaptura(id)).also { guardado[CAPTURA] = id.valor.toString() }
    }

    /**
     * Devuelve la foto que se debe abrir. No basta con [tomada]: algunas cámaras informan que se
     * canceló aunque hayan guardado la foto, y perderla sería peor que preguntar.
     */
    suspend fun alCerrarCamara(tomada: Boolean): DocumentoId? {
        val id = guardado.remove<String>(CAPTURA)?.let { DocumentoId(UUID.fromString(it)) } ?: return null
        return id.takeIf { tomada || it in siSePuede { archivos.listar() }.orEmpty() }
    }

    /** Una sola vez por apertura, y nunca mientras la cámara está abierta. */
    suspend fun buscarPendiente(): DocumentoId? {
        if (yaBusco || guardado.get<String>(CAPTURA) != null) return null
        val pendiente = siSePuede { listOfNotNull(buscarBorrador()) }?.firstOrNull()
        yaBusco = true
        return pendiente
    }

    private companion object {
        const val RECIBIDO = "archivoRecibido"
        const val CAPTURA = "capturaEnCurso"
    }
}
