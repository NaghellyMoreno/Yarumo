package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.ConfigurarPin
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Primera apertura: crear el PIN, confirmarlo y decidir si se usa la huella. */
@HiltViewModel
class CrearPinViewModel @Inject constructor(
    private val configurarPin: ConfigurarPin,
    private val activarHuella: ActivarHuella,
    private val control: ControlBloqueo,
    private val huella: DisponibilidadHuella,
) : ViewModel() {
    data class Estado(val confirmando: Boolean = false, val pin: EstadoPin = EstadoPin())

    private val _estado = MutableStateFlow(Estado())
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private val escrito = PinEnEdicion()
    private var elegido = ""

    fun agregarDigito(digito: Int) = editar { escrito.agregar(digito) }

    fun borrarDigito() = editar { escrito.borrar() }

    fun confirmar() {
        val actual = _estado.value
        if (!actual.pin.puedeConfirmar) return
        val texto = escrito.sacar()
        if (!actual.confirmando) elegir(texto) else guardar(texto)
    }

    fun volverAEmpezar(error: ErrorPin? = null) {
        elegido = ""
        escrito.sacar()
        _estado.value = Estado(pin = EstadoPin(error = error))
    }

    /** El sistema ya reconoció la huella una vez. */
    fun activarHuella() {
        viewModelScope.launch {
            siSePuede { activarHuella.invoke() }
            control.terminarOfertaHuella()
        }
    }

    fun omitirHuella() = control.terminarOfertaHuella()

    private fun elegir(texto: String) {
        when (val resultado = Pin.nuevo(texto)) {
            is Resultado.Fallo -> volverAEmpezar(resultado.error.aErrorPin())
            is Resultado.Exito -> {
                elegido = texto
                _estado.value = Estado(confirmando = true)
            }
        }
    }

    private fun guardar(texto: String) {
        if (texto != elegido) return volverAEmpezar(ErrorPin.NO_COINCIDE)
        _estado.update { it.copy(pin = EstadoPin(ocupado = true)) }
        viewModelScope.launch {
            control.abrirAlCrearPin(ofrecerHuella = huella.disponible())
            val resultado = siSePuede { configurarPin(texto) }
            if (resultado !is Resultado.Exito) control.bloquear()
            volverAEmpezar(if (resultado is Resultado.Exito) null else ErrorPin.ALMACEN)
        }
    }

    private fun editar(cambio: () -> Unit) {
        if (!_estado.value.pin.puedeEscribir) return
        cambio()
        _estado.update { it.copy(pin = it.pin.copy(digitos = escrito.texto.length, error = null)) }
    }
}
