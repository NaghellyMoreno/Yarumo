package com.naghellymoreno.yarumo.data.sync

import androidx.room.withTransaction
import com.naghellymoreno.yarumo.data.base.YarumoDatabase
import com.naghellymoreno.yarumo.data.dao.EscrituraDao
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.entidad.FilaSincronizable
import com.naghellymoreno.yarumo.data.entidad.OperacionOutbox
import com.naghellymoreno.yarumo.data.entidad.OutboxEntidad
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

/** Guarda cada fila y su registro en la outbox en la misma transacción (sección 8.1). */
class EscrituraConOutbox @Inject constructor(
    private val base: YarumoDatabase,
    private val reloj: Reloj,
) {
    /** Agrupa varias escrituras: o quedan todas o no queda ninguna. */
    suspend fun <R> enTransaccion(bloque: suspend () -> R): R = base.withTransaction { bloque() }

    /**
     * Inserta la fila o actualiza la que tenga el mismo id. [crear] recibe la fila anterior, si
     * existe, y las columnas de sincronización que debe llevar la nueva.
     */
    suspend fun <T : FilaSincronizable> guardar(
        tabla: String,
        dao: EscrituraDao<T>,
        id: UUID,
        crear: (anterior: T?, sync: ColumnasSync) -> T,
    ) = enTransaccion {
        val ahora = ahora()
        val anterior = dao.obtenerConEliminadas(id)
        // Guardar no debe revivir una fila que otro familiar ya eliminó.
        check(anterior?.sync?.eliminadoEn == null) { "La fila de $tabla está eliminada" }

        val sync = anterior?.sync?.let { it.copy(actualizadoEn = ahora, version = it.version + 1) }
            ?: ColumnasSync(creadoEn = ahora, actualizadoEn = ahora)
        val fila = crear(anterior, sync)
        if (anterior == null) dao.insertar(fila) else dao.actualizar(fila)
        registrar(
            tabla = tabla,
            id = id,
            operacion = if (anterior == null) OperacionOutbox.INSERTAR else OperacionOutbox.ACTUALIZAR,
            cargaJson = CargaJson.completa(fila),
            ahora = ahora,
        )
    }

    /** Se debe llamar dentro de [enTransaccion], junto con la escritura que registra. */
    internal suspend fun registrar(
        tabla: String,
        id: UUID,
        operacion: OperacionOutbox,
        cargaJson: String,
        ahora: Instant,
    ) {
        base.outboxDao().agregar(
            OutboxEntidad(
                tabla = tabla,
                registroId = id,
                operacion = operacion,
                cargaJson = cargaJson,
                creadoEn = ahora,
            ),
        )
    }

    /** En milisegundos, la precisión de la base: la outbox y la fila llevan la misma hora. */
    internal fun ahora(): Instant = reloj.ahora().truncatedTo(ChronoUnit.MILLIS)
}
