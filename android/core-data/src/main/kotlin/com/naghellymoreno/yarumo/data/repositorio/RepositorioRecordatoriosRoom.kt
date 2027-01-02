package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.dao.RecordatorioDao
import com.naghellymoreno.yarumo.data.entidad.RecordatorioEntidad
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.modelo.RecordatoriosActivos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RepositorioRecordatoriosRoom @Inject constructor(
    private val recordatorios: RecordatorioDao,
) : RepositorioRecordatorios {
    override fun observar(pendienteId: PendienteId): Flow<Recordatorios?> =
        recordatorios.observar(pendienteId.valor).map { it?.aDominio() }

    override suspend fun obtenerActivos(): List<RecordatoriosActivos> = recordatorios.obtenerActivos().map {
        RecordatoriosActivos(it.recordatorio.aDominio(), it.fechaHora, it.todoElDia)
    }

    override suspend fun guardar(recordatorios: Recordatorios) = this.recordatorios.guardar(
        RecordatorioEntidad(
            pendienteId = recordatorios.pendienteId.valor,
            unDiaAntes = Antelacion.UN_DIA_ANTES in recordatorios.antelaciones,
            dosHorasAntes = Antelacion.DOS_HORAS_ANTES in recordatorios.antelaciones,
            aLaHora = Antelacion.A_LA_HORA in recordatorios.antelaciones,
            atendidoHasta = recordatorios.atendidoHasta,
        ),
    )

    override suspend fun marcarAtendidos(pendienteId: PendienteId, hasta: Instant) =
        recordatorios.marcarAtendidos(pendienteId.valor, hasta)
}

private fun RecordatorioEntidad.aDominio() = Recordatorios(
    pendienteId = PendienteId(pendienteId),
    antelaciones = setOfNotNull(
        Antelacion.UN_DIA_ANTES.takeIf { unDiaAntes },
        Antelacion.DOS_HORAS_ANTES.takeIf { dosHorasAntes },
        Antelacion.A_LA_HORA.takeIf { aLaHora },
    ),
    atendidoHasta = atendidoHasta,
)
