package com.naghellymoreno.yarumo.data.mapeador

import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MapeadoresTest {
    private val sync = ColumnasSync(Instant.EPOCH, Instant.ofEpochMilli(5), version = 3, seqServidor = 7)

    @Test
    fun `ir a la entidad y volver conserva todos los campos`() = with(ModelosFicticios) {
        assertEquals(grupo, grupo.aEntidad(sync).aDominio())
        assertEquals(persona, persona.aEntidad(sync).aDominio())
        assertEquals(filiacion, filiacion.aEntidad(sync).aDominio())
        assertEquals(pareja, pareja.aEntidad(sync).aDominio())
        assertEquals(acceso, acceso.aEntidad(sync).aDominio())
        assertEquals(especialidad, especialidad.aEntidad(sync).aDominio())
        assertEquals(documento, documento.aEntidad(sync).aDominio())
        assertEquals(pendiente, pendiente.aEntidad(sync, extraccionId = null).aDominio())
        assertEquals(antecedente, antecedente.aEntidad(sync).aDominio())
    }

    @Test
    fun `conserva las referencias nulas`() = with(ModelosFicticios) {
        val sinOrigen = pendiente.copy(documentoOrigenId = null, fechaHora = null)
        assertEquals(sinOrigen, sinOrigen.aEntidad(sync, extraccionId = null).aDominio())
        val sinDocumento = antecedente.copy(documentoId = null)
        assertEquals(sinDocumento, sinDocumento.aEntidad(sync).aDominio())
    }

    @Test
    fun `la entidad lleva las columnas de sincronizacion y la extraccion recibidas`() {
        val extraccion = UUID(0, 5)
        val entidad = ModelosFicticios.pendiente.aEntidad(sync, extraccion)
        assertEquals(sync, entidad.sync)
        assertEquals(extraccion, entidad.extraccionId)
    }
}
