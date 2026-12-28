package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.ConsultarEspera
import com.naghellymoreno.yarumo.domain.casosdeuso.VerificarPin
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BloqueoViewModel @Inject constructor(
    private val verificarPin: VerificarPin,
    private val consultarEspera: ConsultarEspera,
    private val almacen: AlmacenSeguridad,
    private val control: ControlBloqueo,
    private val huella: DisponibilidadHuella,
) : ViewModel() {
    data class Estado(val pin: EstadoPin = EstadoPin(), val puedeUsarHuella: Boolean = false)

    private val _estado = MutableStateFlow(Estado())
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private val escrito = PinEnEdicion()
    private var espera: Job? = null

    fun alMostrar() {
        viewModelScope.launch {
            val activa = siSePuede { almacen.estado.first().huellaActiva } == true
            _estado.update { it.copy(puedeUsarHuella = activa && huella.disponible()) }
        }
        contarEspera()
    }

    /** Al salir de la pantalla no quedan dígitos a medias ni una cuenta corriendo. */
    fun alOcultar() {
        espera?.cancel()
        escrito.sacar()
        _estado.update { it.copy(pin = it.pin.copy(digitos = 0, error = null)) }
    }

    fun agregarDigito(digito: Int) = editar { escrito.agregar(digito) }

    fun borrarDigito() = editar { escrito.borrar() }

    fun confirmar() {
        if (!_estado.value.pin.puedeConfirmar) return
        val texto = escrito.sacar()
        cambiarPin { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            val resultado = siSePuede { verificarPin(texto) }
            cambiarPin { EstadoPin() }
            when (resultado) {
                is Resultado.Exito -> control.desbloquear()
                is Resultado.Fallo -> {
                    cambiarPin { it.copy(error = resultado.error.aErrorPin()) }
                    contarEspera()
                }
                null -> cambiarPin { it.copy(error = ErrorPin.ALMACEN) }
            }
        }
    }

    /** El sistema ya reconoció la huella. */
    fun desbloquearConHuella() {
        if (_estado.value.puedeUsarHuella) control.desbloquear()
    }

    private fun editar(cambio: () -> Unit) {
        if (!_estado.value.pin.puedeEscribir) return
        cambio()
        cambiarPin { it.copy(digitos = escrito.texto.length, error = null) }
    }

    private fun contarEspera() {
        espera?.cancel()
        espera = viewModelScope.launch {
            siSePuede {
                consultarEspera.cuentaRegresiva().collect { segundos ->
                    cambiarPin { it.copy(esperaSegundos = segundos) }
                }
            }
        }
    }

    private fun cambiarPin(cambio: (EstadoPin) -> EstadoPin) = _estado.update { it.copy(pin = cambio(it.pin)) }
}
