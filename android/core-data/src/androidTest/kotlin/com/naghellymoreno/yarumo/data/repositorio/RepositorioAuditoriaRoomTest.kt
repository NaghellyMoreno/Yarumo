package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.entidad.EventoAuditoriaEntidad
import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.domain.modelo.AccionAuditoria
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoria
import com.naghellymoreno.yarumo.domain.modelo.EventoAuditoriaId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositorioAuditoriaRoomTest : PruebaDeRepositorio() {
    private val repositorio by lazy { RepositorioAuditoriaRoom(base.auditoriaDao()) }

    private fun evento(numero: Long, en: Instant) = EventoAuditoria(
        EventoAuditoriaId(id(numero)), AccionAuditoria.COMPARTIR, DocumentoId(id(60)), UsuarioId(id(90)), en,
    )

    @Test
    fun guardaElEventoYLoEntregaDelMasAntiguoAlMasReciente() = runTest {
        repositorio.registrar(evento(2, DESPUES))
        repositorio.registrar(evento(1, CREACION))

        fun fila(numero: Long, en: Instant) =
            EventoAuditoriaEntidad(id(numero), id(90), AccionAuditoria.COMPARTIR, "documentos", id(60), en)
        assertEquals(listOf(fila(1, CREACION), fila(2, DESPUES)), base.auditoriaDao().obtenerLote(10))
        assertEquals(1, base.auditoriaDao().obtenerLote(1).size)
        assertEquals("No pasa por la outbox", 0, outbox().size)
    }

    /** Las mismas columnas y el mismo tipo de valor que `auditoria` en el servidor, y nada más. */
    @Test
    fun noGuardaContenidoDelDocumento() = runTest {
        repositorio.registrar(evento(1, CREACION))
        base.openHelper.readableDatabase.query("SELECT * FROM auditoria_por_enviar").use {
            it.moveToFirst()
            assertEquals(setOf("id", "usuario_id", "accion", "entidad", "entidad_id", "en"), it.columnNames.toSet())
            assertEquals("compartir", it.getString(it.getColumnIndexOrThrow("accion")))
        }
    }
}
