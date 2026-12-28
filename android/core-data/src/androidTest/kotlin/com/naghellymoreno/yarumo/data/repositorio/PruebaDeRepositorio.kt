package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.data.entidad.OutboxEntidad
import com.naghellymoreno.yarumo.data.soporte.BaseEnMemoria
import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.sync.EscrituraConOutbox
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.time.Duration
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule

abstract class PruebaDeRepositorio {
    @get:Rule
    val enMemoria = BaseEnMemoria()

    protected val base get() = enMemoria.base
    protected val reloj = RelojManual()
    protected val escritura by lazy { EscrituraConOutbox(base, reloj) }

    class RelojManual(var instante: Instant = CREACION) : Reloj {
        override fun ahora(): Instant = instante
        override fun hoy(): LocalDate = error("No se usa")
        override fun tiempoDesdeArranque(): Duration = error("No se usa")
        override fun marcaDeArranque(): Long = error("No se usa")
    }

    protected suspend fun outbox(): List<OutboxEntidad> = base.outboxDao().obtenerLote(100)

    /**
     * Guarda, avanza el reloj y vuelve a guardar. Comprueba las columnas de sincronización de la
     * fila y que cada escritura dejó su registro en la outbox.
     */
    protected suspend fun comprobarCreacionYCambio(
        tabla: String,
        id: UUID,
        sync: suspend () -> ColumnasSync?,
        crear: suspend () -> Unit,
        cambiar: suspend () -> Unit,
    ) {
        val previos = outbox().size
        crear()
        assertEquals(ColumnasSync(CREACION, CREACION), sync())
        reloj.instante = DESPUES
        cambiar()
        assertEquals(ColumnasSync(CREACION, DESPUES, version = 2), sync())

        val nuevos = outbox().drop(previos)
        assertEquals(
            listOf(
                listOf(tabla, id, OperacionOutbox.INSERTAR, CREACION, 0),
                listOf(tabla, id, OperacionOutbox.ACTUALIZAR, DESPUES, 0),
            ),
            nuevos.map { listOf(it.tabla, it.registroId, it.operacion, it.creadoEn, it.intentos) },
        )
        assertEquals(listOf(1, 2), nuevos.map { JSONObject(it.cargaJson).getInt("version") })
        assertEquals(id.toString(), JSONObject(nuevos.last().cargaJson).getString("id"))
    }
}
