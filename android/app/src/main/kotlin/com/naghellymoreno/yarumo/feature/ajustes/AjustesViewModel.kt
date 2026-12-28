package com.naghellymoreno.yarumo.feature.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarTiempoBloqueo
import com.naghellymoreno.yarumo.domain.casosdeuso.DesactivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.PermitirCapturas
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.DisponibilidadHuella
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AjustesViewModel @Inject constructor(
    almacen: AlmacenSeguridad,
    private val activarHuella: ActivarHuella,
    private val desactivarHuella: DesactivarHuella,
    private val cambiarTiempoBloqueo: CambiarTiempoBloqueo,
    private val permitirCapturas: PermitirCapturas,
    private val huella: DisponibilidadHuella,
) : ViewModel() {
    data class Estado(
        val huellaDisponible: Boolean,
        val huellaActiva: Boolean,
        val tiempoBloqueo: TiempoBloqueo,
        val permitirCapturas: Boolean,
    )

    private val huellaDisponible = MutableStateFlow(huella.disponible())

    /** `null` mientras se lee. Si falla la lectura, ControlBloqueo ya cubre la app con el aviso. */
    val estado: StateFlow<Estado?> = combine(almacen.estado, huellaDisponible) { seguridad, disponible ->
        Estado(disponible, seguridad.huellaActiva, seguridad.tiempoBloqueo, seguridad.permitirCapturas)
    }
        .catch { }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** La persona pudo registrar o borrar huellas en los ajustes del celular. */
    fun alMostrar() {
        huellaDisponible.value = huella.disponible()
    }

    /** El sistema ya reconoció la huella una vez. */
    fun activarHuella() = guardar { activarHuella.invoke() }

    fun desactivarHuella() = guardar { desactivarHuella.invoke() }

    fun cambiarTiempo(tiempo: TiempoBloqueo) = guardar { cambiarTiempoBloqueo(tiempo) }

    fun permitirCapturas(permitir: Boolean) = guardar { permitirCapturas.invoke(permitir) }

    /** Si no se puede guardar, la pantalla sigue mostrando el valor anterior. */
    private fun guardar(bloque: suspend () -> Any) {
        viewModelScope.launch { siSePuede(bloque) }
    }
}
