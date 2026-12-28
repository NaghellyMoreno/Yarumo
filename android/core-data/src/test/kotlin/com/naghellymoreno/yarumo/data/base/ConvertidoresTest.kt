package com.naghellymoreno.yarumo.data.base

import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ConvertidoresTest {
    private val convertidores = Convertidores()

    @Test
    fun `guarda los enums con los valores de la seccion 7_1`() = with(convertidores) {
        comprobar(listOf("m", "f", "x"), ::sexoATexto, ::textoASexo)
        comprobar(listOf("administrador", "colaborador", "lector"), ::rolATexto, ::textoARol)
        comprobar(listOf("activo", "revocado"), ::estadoAccesoATexto, ::textoAEstadoAcceso)
        comprobar(listOf("biologica", "adoptiva"), ::tipoFiliacionATexto, ::textoATipoFiliacion)
        comprobar(listOf("documento", "relato_familiar"), ::fuenteAntecedenteATexto, ::textoAFuenteAntecedente)
        comprobar(listOf("pendiente", "realizado", "cancelado"), ::estadoPendienteATexto, ::textoAEstadoPendiente)
        comprobar(
            listOf("examen", "consulta", "cita", "procedimiento", "medicamento_por_reclamar"),
            ::tipoPendienteATexto,
            ::textoATipoPendiente,
        )
        comprobar(
            listOf("guardado_local", "subiendo", "en_cola_ia", "procesando", "por_confirmar", "listo", "error"),
            ::estadoProcesoATexto,
            ::textoAEstadoProceso,
        )
        comprobar(listOf("insertar", "actualizar", "eliminar"), ::operacionOutboxATexto, ::textoAOperacionOutbox)
    }

    /** Los textos van en el orden del enum, así que también falla si se agrega un valor sin probar. */
    private inline fun <reified E : Enum<E>> comprobar(
        textos: List<String>,
        aTexto: (E) -> String,
        aEnum: (String) -> E,
    ) {
        assertEquals(textos, enumValues<E>().map(aTexto))
        assertEquals(enumValues<E>().toList(), textos.map(aEnum))
    }

    @Test
    fun `rechaza un texto desconocido en lugar de adivinar`() {
        assertThrows(IllegalArgumentException::class.java) { convertidores.textoARol("otro") }
        assertThrows(NoSuchElementException::class.java) { convertidores.textoASexo("otro") }
    }

    @Test
    fun `convierte fechas a texto ISO`() {
        val fecha = LocalDate.of(1952, 3, 7)
        assertEquals("1952-03-07", convertidores.fechaATexto(fecha))
        assertEquals(fecha, convertidores.textoAFecha("1952-03-07"))
    }

    @Test
    fun `convierte instantes a milisegundos`() {
        val instante = Instant.parse("2026-12-27T15:30:00.123Z")
        val milisegundos = convertidores.instanteAMilisegundos(instante)
        assertEquals(instante.toEpochMilli(), milisegundos)
        assertEquals(instante, convertidores.milisegundosAInstante(milisegundos))
    }

    @Test
    fun `convierte UUID a texto`() {
        val id = UUID.fromString("00000000-0000-7000-8000-000000000101")
        assertEquals("00000000-0000-7000-8000-000000000101", convertidores.uuidATexto(id))
        assertEquals(id, convertidores.textoAUuid("00000000-0000-7000-8000-000000000101"))
    }

    @Test
    fun `conserva los nulos`() {
        assertNull(convertidores.uuidATexto(null))
        assertNull(convertidores.textoAUuid(null))
        assertNull(convertidores.fechaATexto(null))
        assertNull(convertidores.textoAFecha(null))
        assertNull(convertidores.instanteAMilisegundos(null))
        assertNull(convertidores.milisegundosAInstante(null))
    }
}
