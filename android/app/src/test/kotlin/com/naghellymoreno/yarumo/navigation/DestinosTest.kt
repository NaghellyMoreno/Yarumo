package com.naghellymoreno.yarumo.navigation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DestinosTest {

    @Test
    fun `la barra inferior muestra las cuatro secciones en orden`() {
        assertEquals(
            listOf(Ruta.InicioPaciente, Ruta.Especialidades, Ruta.Pendientes, Ruta.Archivos),
            DestinoPrincipal.entries.map { it.ruta },
        )
    }
}
