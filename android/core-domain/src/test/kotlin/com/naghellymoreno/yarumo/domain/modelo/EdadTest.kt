package com.naghellymoreno.yarumo.domain.modelo

import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EdadTest {
    private val persona = personaFicticia(1, fechaNacimiento = LocalDate.of(1980, 6, 15))

    @Test
    fun `cumple años el mismo día`() {
        assertEquals(45, persona.edad(LocalDate.of(2026, 6, 14)))
        assertEquals(46, persona.edad(LocalDate.of(2026, 6, 15)))
    }

    @Test
    fun `usa la edad al fallecer`() {
        val fallecida = persona.copy(fallecido = true, fechaFallecimiento = LocalDate.of(2000, 1, 1))
        assertEquals(19, fallecida.edad(LocalDate.of(2026, 6, 15)))
    }

    @Test
    fun `no la calcula si falta una fecha`() {
        assertNull(personaFicticia(2).edad(LocalDate.of(2026, 6, 15)))
        assertNull(persona.copy(fallecido = true).edad(LocalDate.of(2026, 6, 15)))
    }
}
