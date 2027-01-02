package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.modelo.RecordatoriosActivos
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Solo de este celular: nada de aquí se envía al servidor. */
interface RepositorioRecordatorios {
    /** `null` si nunca se configuraron. */
    fun observar(pendienteId: PendienteId): Flow<Recordatorios?>

    /** Los de todos los pacientes. Omite los pendientes sin fecha, realizados, cancelados o eliminados. */
    suspend fun obtenerActivos(): List<RecordatoriosActivos>

    suspend fun guardar(recordatorios: Recordatorios)

    /** No hace nada si el pendiente no tiene recordatorios. */
    suspend fun marcarAtendidos(pendienteId: PendienteId, hasta: Instant)
}
