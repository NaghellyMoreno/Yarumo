package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.AlmacenSeguridadEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.HashPinFalso
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** ActivarHuella, DesactivarHuella, CambiarTiempoBloqueo y PermitirCapturas. */
class PreferenciasBloqueoTest {
    private val almacen = AlmacenSeguridadEnMemoria()

    @Test
    fun `la huella exige tener PIN`() = runTest {
        assertFallo(ErrorDominio.PinNoConfigurado, ActivarHuella(almacen)())
        assertFalse(almacen.estado.value.huellaActiva)
    }

    @Test
    fun `activa y desactiva la huella`() = runTest {
        ConfigurarPin(almacen, HashPinFalso())("2580").valorExitoso()
        ActivarHuella(almacen)().valorExitoso()
        assertTrue(almacen.estado.value.huellaActiva)
        DesactivarHuella(almacen)()
        assertFalse(almacen.estado.value.huellaActiva)
    }

    @Test
    fun `cambia el tiempo de bloqueo`() = runTest {
        CambiarTiempoBloqueo(almacen)(TiempoBloqueo.UN_MINUTO)
        assertEquals(TiempoBloqueo.UN_MINUTO, almacen.estado.value.tiempoBloqueo)
    }

    @Test
    fun `las capturas están bloqueadas hasta que se permiten`() = runTest {
        assertFalse(almacen.estado.value.permitirCapturas)
        PermitirCapturas(almacen)(true)
        assertTrue(almacen.estado.value.permitirCapturas)
    }
}
