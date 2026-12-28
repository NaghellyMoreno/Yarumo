package com.naghellymoreno.yarumo.domain.seguridad

import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PoliticaIntentosTest {
    private val reloj = RelojFalso()
    private val politica = PoliticaIntentos(reloj)

    private fun trasFallos(cantidad: Int) =
        (1..cantidad).fold(EstadoSeguridad()) { estado, _ -> politica.registrarFallo(estado) }

    @Test
    fun `los primeros cuatro errores no hacen esperar`() {
        assertNull(trasFallos(4).espera)
        assertEquals(4, trasFallos(4).intentosFallidos)
    }

    @Test
    fun `desde el quinto error la espera crece hasta 15 minutos`() {
        val esperas = (5..10).map { politica.restante(trasFallos(it).espera) }
        assertEquals(listOf(30.seconds, 1.minutes, 5.minutes, 15.minutes, 15.minutes, 15.minutes), esperas)
    }

    @Test
    fun `la espera baja con el tiempo y termina en cero`() {
        val espera = trasFallos(5).espera
        reloj.avanzar(20.seconds)
        assertEquals(10.seconds, politica.restante(espera))
        reloj.avanzar(1.minutes)
        assertEquals(Duration.ZERO, politica.restante(espera))
    }

    @Test
    fun `cambiar la hora del celular no acorta la espera`() {
        val espera = trasFallos(5).espera
        reloj.cambiarHora(24.hours)
        assertEquals(30.seconds, politica.restante(espera))
    }

    @Test
    fun `reiniciar el celular vuelve a empezar la espera`() {
        val estado = trasFallos(7)
        reloj.avanzar(4.minutes)
        reloj.reiniciarCelular()
        assertEquals(5.minutes, politica.restante(estado.espera))

        val ajustado = politica.ajustarPorReinicio(estado)
        reloj.avanzar(2.minutes)
        assertEquals(3.minutes, politica.restante(ajustado.espera))
    }

    @Test
    fun `sin reinicio no cambia la espera`() {
        val estado = trasFallos(5)
        reloj.avanzar(10.seconds)
        assertEquals(estado, politica.ajustarPorReinicio(estado))
    }

    @Test
    fun `un acierto reinicia la cuenta`() {
        val estado = politica.registrarAcierto(trasFallos(6))
        assertEquals(0, estado.intentosFallidos)
        assertNull(estado.espera)
    }
}
