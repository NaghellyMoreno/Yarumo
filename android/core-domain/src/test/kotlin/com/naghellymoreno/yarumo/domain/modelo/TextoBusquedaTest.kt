package com.naghellymoreno.yarumo.domain.modelo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TextoBusquedaTest {
    @Test
    fun `la clave ignora tildes, mayúsculas y espacios de más`() {
        listOf("Tórax", "torax", " TÓRAX ", "To\u0301rax").forEach { assertEquals("torax", it.claveDeTexto()) }
        assertEquals("columna lumbar", "Columna   lumbar".claveDeTexto())
        assertEquals("muneca", "Muñeca".claveDeTexto())
    }

    @Test
    fun `las palabras no llevan signos ni se repiten`() {
        assertEquals(listOf("torax", "5", "mg"), "¿Tórax* \"5-mg\" TORAX?".palabrasDeBusqueda())
        assertEquals(emptyList<String>(), " *\"- ".palabrasDeBusqueda())
    }

    @Test
    fun `agrupa las partes iguales y deja la más usada`() {
        assertEquals(
            listOf("Cabeza", "Tórax"),
            agruparPartesCuerpo(mapOf("torax" to 1, "Tórax" to 3, "TORAX " to 1, "Cabeza" to 1, " " to 9)),
        )
    }
}
