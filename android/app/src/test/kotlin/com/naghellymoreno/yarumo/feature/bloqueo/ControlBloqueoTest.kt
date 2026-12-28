package com.naghellymoreno.yarumo.feature.bloqueo

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSeguridadEnMemoria
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaBloqueo
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.flow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ControlBloqueoTest {
    private val app = object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = error("No se usa")
    }

    private fun EntornoBloqueo.salirYVolver(tiempo: Duration) {
        control.onStop(app)
        reloj.avanzar(tiempo)
        control.onStart(app)
    }

    @Test
    fun `sin PIN pide crearlo aunque se intente abrir`() = probarBloqueo {
        assertEquals(EstadoBloqueo.SIN_PIN, control.estado.value)
        control.desbloquear()
        assertEquals(EstadoBloqueo.SIN_PIN, control.estado.value)
    }

    @Test
    fun `empieza bloqueada en el arranque en frío`() = probarBloqueo {
        configurarPin("2580")
        control.onStart(app)
        assertEquals(EstadoBloqueo.BLOQUEADA, control.estado.value)
    }

    @Test
    fun `bloquea tras 5 minutos en segundo plano y no antes`() = probarBloqueo {
        configurarPin("2580")
        control.desbloquear()
        salirYVolver(5.minutes - 1.seconds)
        assertEquals(EstadoBloqueo.DESBLOQUEADA, control.estado.value)
        salirYVolver(5.minutes)
        assertEquals(EstadoBloqueo.BLOQUEADA, control.estado.value)
    }

    @Test
    fun `con bloqueo inmediato queda bloqueada desde que sale`() = probarBloqueo {
        configurarPin("2580")
        almacen.actualizar { it.copy(tiempoBloqueo = TiempoBloqueo.INMEDIATO) }
        control.desbloquear()
        control.onStop(app)
        assertEquals(EstadoBloqueo.BLOQUEADA, control.estado.value)
    }

    @Test
    fun `las capturas solo se permiten con el ajuste activo y la app abierta`() = probarBloqueo {
        configurarPin("2580")
        control.desbloquear()
        assertFalse(control.capturasPermitidas.value)
        almacen.actualizar { it.copy(permitirCapturas = true) }
        assertTrue(control.capturasPermitidas.value)
        control.bloquear()
        assertFalse(control.capturasPermitidas.value)
    }

    @Test
    fun `si no se puede leer el almacén sigue cubierta`() = probarBloqueo {
        val danado = object : AlmacenSeguridad by AlmacenSeguridadEnMemoria() {
            override val estado = flow<Nothing> { throw IOException("dañado") }
        }
        val control = ControlBloqueo(danado, PoliticaBloqueo(reloj), reloj, alcance.backgroundScope)
        control.iniciar()
        control.desbloquear()
        assertEquals(EstadoBloqueo.ERROR, control.estado.value)
    }
}
