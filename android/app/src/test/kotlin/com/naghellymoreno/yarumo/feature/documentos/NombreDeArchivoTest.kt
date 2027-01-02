package com.naghellymoreno.yarumo.feature.documentos

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NombreDeArchivoTest {
    @Test
    fun `quita los signos que no sirven en un nombre y conserva las tildes`() {
        assertEquals("Radiografía de tórax", nombreDeArchivo(" Radiografía de tórax "))
        assertEquals(".. .. clave", nombreDeArchivo("../../clave"))
        assertEquals("Documento", nombreDeArchivo("///"))
        assertEquals(80, nombreDeArchivo("a".repeat(200)).length)
    }
}
