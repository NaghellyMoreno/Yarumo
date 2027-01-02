package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.estaVencido
import com.naghellymoreno.yarumo.domain.modelo.ordenPorFecha
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Pendientes por hacer desde ahora, del más cercano al más lejano. Omite vencidos y sin fecha. */
class ObtenerProximosPendientes(
    private val pendientes: RepositorioPendientes,
    private val reloj: Reloj,
) {
    /** La hora se consulta en cada emisión, no al empezar a observar. */
    operator fun invoke(pacienteId: PersonaId, limite: Int = LIMITE_POR_DEFECTO): Flow<List<Pendiente>> =
        pendientes.observarDelPaciente(pacienteId).map { lista ->
            val ahora = reloj.ahora()
            val zona = reloj.zona()
            lista
                .filter { it.estado == EstadoPendiente.PENDIENTE }
                .filter { it.fechaHora != null && !it.estaVencido(ahora, zona) }
                .sortedWith(ordenPorFecha(zona))
                .take(limite)
        }

    companion object {
        const val LIMITE_POR_DEFECTO = 5
    }
}
