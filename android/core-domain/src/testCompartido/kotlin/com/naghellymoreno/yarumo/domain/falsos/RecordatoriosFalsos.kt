package com.naghellymoreno.yarumo.domain.falsos

import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarRecordatorios
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.modelo.RecordatoriosActivos
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.soporte.Alarma
import com.naghellymoreno.yarumo.domain.soporte.Avisos
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class RepositorioRecordatoriosEnMemoria(
    private val pendientes: RepositorioPendientesEnMemoria,
) : RepositorioRecordatorios {
    private val recordatorios = MutableStateFlow<Map<PendienteId, Recordatorios>>(emptyMap())

    override fun observar(pendienteId: PendienteId): Flow<Recordatorios?> = recordatorios.map { it[pendienteId] }

    override suspend fun obtenerActivos(): List<RecordatoriosActivos> = pendientes.todos.mapNotNull { pendiente ->
        val suyos = recordatorios.value[pendiente.id]?.takeIf { it.antelaciones.isNotEmpty() }
        val fecha = pendiente.fechaHora?.takeIf { pendiente.estado == EstadoPendiente.PENDIENTE }
        if (suyos == null || fecha == null) null else RecordatoriosActivos(suyos, fecha, pendiente.todoElDia)
    }

    override suspend fun guardar(recordatorios: Recordatorios) =
        this.recordatorios.update { it + (recordatorios.pendienteId to recordatorios) }

    override suspend fun marcarAtendidos(pendienteId: PendienteId, hasta: Instant) = recordatorios.update { mapa ->
        mapa[pendienteId]?.let { mapa + (pendienteId to it.copy(atendidoHasta = hasta)) } ?: mapa
    }
}

class AlarmaFalsa : Alarma {
    var hora: Instant? = null
    var veces = 0

    override suspend fun programar(hora: Instant?) {
        this.hora = hora
        veces++
    }
}

class AvisosFalsos : Avisos {
    data class Mostrado(val pendienteId: PendienteId, val yaEsHora: Boolean)

    val mostrados = mutableListOf<Mostrado>()
    val retirados = mutableListOf<PendienteId>()

    override fun mostrar(pendienteId: PendienteId, yaEsHora: Boolean) {
        mostrados += Mostrado(pendienteId, yaEsHora)
    }

    override fun retirar(pendienteId: PendienteId) {
        retirados += pendienteId
    }
}

class AlmacenPreferenciasEnMemoria(inicial: Preferencias = Preferencias()) : AlmacenPreferencias {
    override val preferencias = MutableStateFlow(inicial)

    override suspend fun actualizar(cambio: (Preferencias) -> Preferencias): Preferencias =
        cambio(preferencias.value).also { preferencias.value = it }
}

/** Los recordatorios completos en memoria, con una alarma y unas notificaciones que solo se anotan. */
class EntornoRecordatorios(
    val pendientes: RepositorioPendientesEnMemoria = RepositorioPendientesEnMemoria(),
    val reloj: Reloj = RelojFalso(),
) {
    val repositorio = RepositorioRecordatoriosEnMemoria(pendientes)
    val alarma = AlarmaFalsa()
    val avisos = AvisosFalsos()
    val actualizar = ActualizarRecordatorios(repositorio, alarma, avisos, reloj)
    val cambiar = CambiarRecordatorios(pendientes, repositorio, actualizar, reloj)
}
