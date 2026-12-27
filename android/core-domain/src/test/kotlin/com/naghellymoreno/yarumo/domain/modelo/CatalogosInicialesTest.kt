package com.naghellymoreno.yarumo.domain.modelo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CatalogosInicialesTest {

    @Test
    fun `incluye las nueve especialidades de RF-02 en orden`() {
        assertEquals(
            listOf(
                "Medicina Interna",
                "Medicina de Urgencias",
                "Neurología",
                "Cardiología",
                "Endocrinología",
                "Neumología",
                "Oftalmología",
                "Radiología e Imágenes Diagnósticas",
                "General / Otras",
            ),
            ESPECIALIDADES_INICIALES.sortedBy { it.orden }.map { it.nombre },
        )
        assertTrue(ESPECIALIDADES_INICIALES.all { it.activa })
    }

    @Test
    fun `incluye los once tipos de documento de RF-03`() {
        assertEquals(
            listOf(
                "Radiografía",
                "Tomografía",
                "Resonancia",
                "Ecografía",
                "Laboratorio",
                "Consulta",
                "Fórmula médica",
                "Orden",
                "Procedimiento",
                "Epicrisis",
                "Otro",
            ),
            TIPOS_DOCUMENTO_INICIALES.map { it.nombre },
        )
    }

    @Test
    fun `solo cuatro tipos son imagenes diagnosticas`() {
        assertEquals(
            listOf("Radiografía", "Tomografía", "Resonancia", "Ecografía"),
            TIPOS_DOCUMENTO_INICIALES.filter { it.esImagenDiagnostica }.map { it.nombre },
        )
    }

    @Test
    fun `los ids no se repiten`() {
        val ids = ESPECIALIDADES_INICIALES.map { it.id.valor } + TIPOS_DOCUMENTO_INICIALES.map { it.id.valor }
        assertEquals(ids.size, ids.toSet().size)
    }
}
