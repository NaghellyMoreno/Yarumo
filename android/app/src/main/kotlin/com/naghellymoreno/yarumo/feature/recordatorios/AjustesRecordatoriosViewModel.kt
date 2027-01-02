package com.naghellymoreno.yarumo.feature.recordatorios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPreferencias
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AjustesRecordatoriosViewModel @Inject constructor(
    private val almacen: AlmacenPreferencias,
    private val cambiar: CambiarPreferencias,
    private val permiso: PermisoAlarmasExactas,
) : ViewModel() {
    data class Estado(val recordarAjenos: Boolean, val puntuales: Boolean, val permisoConcedido: Boolean)

    private val concedido = MutableStateFlow(permiso.concedido())

    /** `null` mientras se lee. Los puntuales solo figuran activos si el celular de verdad los permite. */
    val estado: StateFlow<Estado?> = combine(almacen.preferencias, concedido) { preferencias, permitido ->
        Estado(preferencias.recordarAjenos, preferencias.recordatoriosPuntuales && permitido, permitido)
    }
        .catch { }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Al entrar y al volver de los ajustes del celular. Si no se concedió, la elección se descarta. */
    fun alMostrar() {
        concedido.value = permiso.concedido()
        viewModelScope.launch {
            siSePuede {
                if (almacen.preferencias.first().recordatoriosPuntuales) {
                    cambiar { it.copy(recordatoriosPuntuales = permiso.concedido()) }
                }
                Unit
            }
        }
    }

    fun recordarAjenos(activar: Boolean) = guardar { it.copy(recordarAjenos = activar) }

    /** Se guarda antes de ir a pedir el permiso: [alMostrar] lo confirma o lo descarta al volver. */
    fun usarPuntuales(activar: Boolean) = guardar { it.copy(recordatoriosPuntuales = activar) }

    private fun guardar(cambio: (Preferencias) -> Preferencias) {
        viewModelScope.launch { siSePuede { cambiar(cambio) } }
    }
}
