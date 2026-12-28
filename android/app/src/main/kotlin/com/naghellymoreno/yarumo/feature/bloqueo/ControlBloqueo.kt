package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.EstadoSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaBloqueo
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

enum class EstadoBloqueo { CARGANDO, SIN_PIN, BLOQUEADA, OFRECER_HUELLA, DESBLOQUEADA, ERROR }

/**
 * Decide si la app está bloqueada. Hay uno solo por proceso, así que un proceso nuevo siempre
 * empieza bloqueado. Observa el ciclo de vida de toda la app y se usa solo desde el hilo principal:
 * así, al volver, el estado cambia antes de que se dibuje el contenido.
 */
class ControlBloqueo(
    private val almacen: AlmacenSeguridad,
    private val politica: PoliticaBloqueo,
    private val reloj: Reloj,
    private val alcance: CoroutineScope,
) : DefaultLifecycleObserver {
    private val _estado = MutableStateFlow(EstadoBloqueo.CARGANDO)
    val estado: StateFlow<EstadoBloqueo> = _estado.asStateFlow()

    private val _capturasPermitidas = MutableStateFlow(false)

    /** Solo con la app desbloqueada: la pantalla del PIN siempre está protegida. */
    val capturasPermitidas: StateFlow<Boolean> = _capturasPermitidas.asStateFlow()

    private var seguridad: EstadoSeguridad? = null
    private var fallo = false
    private var abierta = false
    private var ofrecerHuella = false
    private var enSegundoPlanoDesde: Duration? = null

    fun iniciar() {
        alcance.launch {
            almacen.estado
                .catch {
                    fallo = true
                    publicar()
                }
                .collect {
                    seguridad = it
                    publicar()
                }
        }
    }

    /** Se llama después de comprobar el PIN o la huella. */
    fun desbloquear() = abrir(ofrecerHuella = false)

    /** Se llama justo antes de guardar el primer PIN; mientras no exista, la app sigue cubierta. */
    fun abrirAlCrearPin(ofrecerHuella: Boolean) = abrir(ofrecerHuella)

    fun terminarOfertaHuella() {
        ofrecerHuella = false
        publicar()
    }

    fun bloquear() {
        abierta = false
        ofrecerHuella = false
        publicar()
    }

    override fun onStop(owner: LifecycleOwner) {
        enSegundoPlanoDesde = reloj.tiempoDesdeArranque()
        // Con "Inmediato" ya queda bloqueada aquí.
        bloquearSiCorresponde()
    }

    override fun onStart(owner: LifecycleOwner) {
        bloquearSiCorresponde()
        enSegundoPlanoDesde = null
    }

    private fun bloquearSiCorresponde() {
        val desde = enSegundoPlanoDesde ?: return
        val tiempo = seguridad?.tiempoBloqueo ?: return
        if (abierta && politica.debeBloquear(desde, tiempo)) bloquear()
    }

    private fun abrir(ofrecerHuella: Boolean) {
        abierta = true
        this.ofrecerHuella = ofrecerHuella
        publicar()
    }

    private fun publicar() {
        val actual = seguridad
        _estado.value = when {
            fallo -> EstadoBloqueo.ERROR
            actual == null -> EstadoBloqueo.CARGANDO
            actual.pin == null -> EstadoBloqueo.SIN_PIN
            !abierta -> EstadoBloqueo.BLOQUEADA
            ofrecerHuella -> EstadoBloqueo.OFRECER_HUELLA
            else -> EstadoBloqueo.DESBLOQUEADA
        }
        _capturasPermitidas.value =
            _estado.value == EstadoBloqueo.DESBLOQUEADA && actual?.permitirCapturas == true
    }
}
