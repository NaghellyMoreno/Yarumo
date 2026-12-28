package com.naghellymoreno.yarumo.feature.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.ConsultarEspera
import com.naghellymoreno.yarumo.domain.casosdeuso.VerificarPin
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.feature.bloqueo.ErrorPin
import com.naghellymoreno.yarumo.feature.bloqueo.EstadoPin
import com.naghellymoreno.yarumo.feature.bloqueo.PinEnEdicion
import com.naghellymoreno.yarumo.feature.bloqueo.aErrorPin
import com.naghellymoreno.yarumo.feature.bloqueo.cuentaRegresiva
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CambiarPinViewModel @Inject constructor(
    private val verificarPin: VerificarPin,
    private val cambiarPin: CambiarPin,
    private val consultarEspera: ConsultarEspera,
) : ViewModel() {
    enum class Paso { ACTUAL, NUEVO, CONFIRMAR, LISTO }

    data class Estado(val paso: Paso = Paso.ACTUAL, val pin: EstadoPin = EstadoPin())

    private val _estado = MutableStateFlow(Estado())
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private val escrito = PinEnEdicion()
    private var actual = ""
    private var nuevo = ""
    private var espera: Job? = null

    /** Se llama al abrir y al cerrar la pantalla: no deja ningún PIN en memoria. */
    fun reiniciar() {
        irA(Paso.ACTUAL)
        contarEspera()
    }

    fun agregarDigito(digito: Int) = editar { escrito.agregar(digito) }

    fun borrarDigito() = editar { escrito.borrar() }

    fun confirmar() {
        if (!_estado.value.pin.puedeConfirmar) return
        val texto = escrito.sacar()
        when (_estado.value.paso) {
            Paso.ACTUAL -> comprobarActual(texto)
            Paso.NUEVO -> elegir(texto)
            Paso.CONFIRMAR -> guardar(texto)
            Paso.LISTO -> Unit
        }
    }

    private fun comprobarActual(texto: String) = ocupado {
        when (val resultado = siSePuede { verificarPin(texto) }) {
            is Resultado.Exito -> {
                irA(Paso.NUEVO)
                actual = texto
            }
            is Resultado.Fallo -> rechazar(resultado)
            null -> irA(Paso.ACTUAL, ErrorPin.ALMACEN)
        }
    }

    private fun elegir(texto: String) {
        when (val resultado = Pin.nuevo(texto)) {
            is Resultado.Fallo -> _estado.value = Estado(Paso.NUEVO, EstadoPin(error = resultado.error.aErrorPin()))
            is Resultado.Exito -> {
                nuevo = texto
                _estado.value = Estado(Paso.CONFIRMAR)
            }
        }
    }

    private fun guardar(texto: String) {
        if (texto != nuevo) {
            nuevo = ""
            _estado.value = Estado(Paso.NUEVO, EstadoPin(error = ErrorPin.NO_COINCIDE))
            return
        }
        ocupado {
            when (val resultado = siSePuede { cambiarPin(actual, texto) }) {
                is Resultado.Exito -> irA(Paso.LISTO)
                is Resultado.Fallo -> rechazar(resultado)
                null -> irA(Paso.ACTUAL, ErrorPin.ALMACEN)
            }
        }
    }

    private fun rechazar(fallo: Resultado.Fallo) {
        irA(Paso.ACTUAL, fallo.error.aErrorPin())
        contarEspera()
    }

    private fun irA(paso: Paso, error: ErrorPin? = null) {
        escrito.sacar()
        actual = ""
        nuevo = ""
        _estado.value = Estado(paso, EstadoPin(error = error))
    }

    private fun ocupado(bloque: suspend () -> Unit) {
        _estado.update { it.copy(pin = EstadoPin(ocupado = true)) }
        viewModelScope.launch { bloque() }
    }

    private fun editar(cambio: () -> Unit) {
        if (!_estado.value.pin.puedeEscribir) return
        cambio()
        _estado.update { it.copy(pin = it.pin.copy(digitos = escrito.texto.length, error = null)) }
    }

    private fun contarEspera() {
        espera?.cancel()
        espera = viewModelScope.launch {
            siSePuede {
                consultarEspera.cuentaRegresiva().collect { segundos ->
                    _estado.update { it.copy(pin = it.pin.copy(esperaSegundos = segundos)) }
                }
            }
        }
    }
}
