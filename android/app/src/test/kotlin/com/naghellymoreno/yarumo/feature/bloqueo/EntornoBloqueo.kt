package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.ConfigurarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.ConsultarEspera
import com.naghellymoreno.yarumo.domain.casosdeuso.VerificarPin
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSeguridadEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.HashPinFalso
import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaBloqueo
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Todo lo que necesitan los ViewModel del bloqueo, en memoria y con un reloj manejable. */
class EntornoBloqueo(val alcance: TestScope) {
    val reloj = RelojFalso()
    val almacen = AlmacenSeguridadEnMemoria()
    val hash = HashPinFalso()
    val politicaIntentos = PoliticaIntentos(reloj)
    val control = ControlBloqueo(almacen, PoliticaBloqueo(reloj), reloj, alcance.backgroundScope)
        .also { it.iniciar() }
    val configurarPin = ConfigurarPin(almacen, hash)
    val verificarPin = VerificarPin(almacen, hash, politicaIntentos)
    val cambiarPin = CambiarPin(almacen, hash, verificarPin)
    val consultarEspera = ConsultarEspera(almacen, politicaIntentos)
    val activarHuella = ActivarHuella(almacen)
    var hayHuella = true
    private val viewModels = ViewModelStore()

    fun <T : ViewModel> T.alTerminarCerrar(): T = also { viewModels.put(it.javaClass.name, it) }

    /** Sin esto, la cuenta regresiva seguiría para siempre: el reloj falso ya no avanza. */
    fun cerrar() = viewModels.clear()

    /** Avanza a la vez el reloj de la app y el de las corrutinas. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun avanzar(tiempo: Duration) {
        reloj.avanzar(tiempo)
        alcance.advanceTimeBy(tiempo)
        alcance.runCurrent()
    }
}

/** El despachador principal se retira al final de todo: los ViewModel lo usan hasta que termina la prueba. */
@OptIn(ExperimentalCoroutinesApi::class)
fun probarBloqueo(prueba: suspend EntornoBloqueo.() -> Unit) {
    val despachador = UnconfinedTestDispatcher()
    Dispatchers.setMain(despachador)
    try {
        runTest(despachador) {
            val entorno = EntornoBloqueo(this)
            try {
                entorno.prueba()
            } finally {
                entorno.cerrar()
            }
        }
    } finally {
        Dispatchers.resetMain()
    }
}

fun escribir(pin: String, agregar: (Int) -> Unit) = pin.forEach { agregar(it.digitToInt()) }
