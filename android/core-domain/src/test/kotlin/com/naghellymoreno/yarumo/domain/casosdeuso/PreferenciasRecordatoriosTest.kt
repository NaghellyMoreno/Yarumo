package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.AlmacenPreferenciasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.RECORDATORIOS_POR_DEFECTO
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PreferenciasRecordatoriosTest {
    private val entorno = EntornoRecordatorios()
    private val almacen = AlmacenPreferenciasEnMemoria()
    private val recibir = RecordarPendientesRecibidos(almacen, entorno.repositorio, entorno.actualizar, entorno.reloj)
    private val fecha = entorno.reloj.ahora().plus(Duration.ofDays(3))
    private val recibido = pendienteFicticio(1, personaFicticia(1).id, fecha)

    private suspend fun antelaciones() = entorno.repositorio.observar(recibido.id).first()?.antelaciones

    @Test
    fun `todo empieza desactivado`() {
        assertEquals(Preferencias(false, false, false), Preferencias())
    }

    @Test
    fun `cambiar una preferencia la guarda y vuelve a programar`() = runTest {
        CambiarPreferencias(almacen, entorno.actualizar)({ it.copy(recordatoriosPuntuales = true) })
        assertEquals(Preferencias(recordatoriosPuntuales = true), almacen.preferencias.value)
        assertEquals(1, entorno.alarma.veces)
    }

    @Test
    fun `desactivada, no pone recordatorios a lo recibido`() = runTest {
        entorno.pendientes.guardar(recibido)
        recibir(listOf(recibido))
        assertNull(antelaciones())
        assertNull(entorno.alarma.hora)
    }

    @Test
    fun `activada, pone los de por defecto y programa`() = runTest {
        almacen.actualizar { it.copy(recordarAjenos = true) }
        entorno.pendientes.guardar(recibido)
        recibir(listOf(recibido))
        assertEquals(RECORDATORIOS_POR_DEFECTO, antelaciones())
        assertEquals(fecha.minus(Duration.ofDays(1)), entorno.alarma.hora)
    }

    @Test
    fun `respeta lo que ya se eligio en este celular`() = runTest {
        almacen.actualizar { it.copy(recordarAjenos = true) }
        entorno.pendientes.guardar(recibido)
        entorno.cambiar(LECTOR, recibido.id, emptySet()).valorExitoso()
        recibir(listOf(recibido))
        assertEquals(emptySet<Any>(), antelaciones())
    }

    @Test
    fun `omite realizados, cancelados y sin fecha`() = runTest {
        almacen.actualizar { it.copy(recordarAjenos = true) }
        listOf(
            recibido.copy(estado = EstadoPendiente.REALIZADO),
            recibido.copy(estado = EstadoPendiente.CANCELADO),
            recibido.copy(fechaHora = null),
        ).forEach {
            recibir(listOf(it))
            assertNull(antelaciones())
        }
    }
}
