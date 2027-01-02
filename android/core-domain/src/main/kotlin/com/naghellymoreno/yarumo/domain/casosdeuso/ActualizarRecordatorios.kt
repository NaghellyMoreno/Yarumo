package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.RecordatoriosActivos
import com.naghellymoreno.yarumo.domain.modelo.momento
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.soporte.Alarma
import com.naghellymoreno.yarumo.domain.soporte.Avisos
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Muestra los avisos que ya tocan y deja programado el siguiente. Siempre parte de lo guardado, así que se
 * puede repetir sin riesgo: al sonar la alarma, al reiniciar, al cambiar la hora y tras cada cambio.
 * Debe haber una sola instancia, para que dos llamadas a la vez no muestren lo mismo.
 */
class ActualizarRecordatorios(
    private val recordatorios: RepositorioRecordatorios,
    private val alarma: Alarma,
    private val avisos: Avisos,
    private val reloj: Reloj,
) {
    private val turno = Mutex()

    suspend operator fun invoke() = turno.withLock { actualizar() }

    /** El pendiente cambió de fecha o de estado: su aviso anterior ya no vale y los que pasaron no cuentan. */
    suspend fun alCambiar(pendienteId: PendienteId) = turno.withLock {
        recordatorios.marcarAtendidos(pendienteId, reloj.ahora())
        avisos.retirar(pendienteId)
        actualizar()
    }

    private suspend fun actualizar() {
        val ahora = reloj.ahora()
        val activos = recordatorios.obtenerActivos()
        activos.forEach { atender(it, ahora) }
        alarma.programar(activos.flatMap { it.momentos().values }.filter { it > ahora }.minOrNull())
    }

    private suspend fun atender(activo: RecordatoriosActivos, ahora: Instant) {
        val (pendienteId, _, atendidoHasta) = activo.recordatorios
        val debidos = activo.momentos().filterValues { it > atendidoHasta && it <= ahora }.keys
        // Un solo aviso por pendiente, aunque se hayan juntado varios con el celular apagado.
        if (debidos.isNotEmpty()) avisos.mostrar(pendienteId, yaEsHora = Antelacion.A_LA_HORA in debidos)
        // Si alguien atrasó la hora, lo atendido quedó en el futuro y callaría los avisos que faltan.
        if (debidos.isNotEmpty() || atendidoHasta > ahora) recordatorios.marcarAtendidos(pendienteId, ahora)
    }

    private fun RecordatoriosActivos.momentos(): Map<Antelacion, Instant> = buildMap {
        recordatorios.antelaciones.forEach { antelacion ->
            antelacion.momento(fechaHora, todoElDia, reloj.zona())?.let { put(antelacion, it) }
        }
    }
}
