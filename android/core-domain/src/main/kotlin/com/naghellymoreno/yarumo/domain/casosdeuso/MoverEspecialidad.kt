package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import kotlinx.coroutines.flow.first

/** Cambia una especialidad de lugar con su vecina. En un extremo no hace nada. */
class MoverEspecialidad(private val especialidades: RepositorioEspecialidades) {
    enum class Direccion { ARRIBA, ABAJO }

    suspend operator fun invoke(
        actor: Actor,
        grupoId: GrupoId,
        id: EspecialidadId,
        direccion: Direccion,
    ): Resultado<List<Especialidad>> {
        if (!PoliticaAcceso.puedeGestionarCatalogo(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val actuales = especialidades.observarDelGrupo(grupoId).first()
        val origen = actuales.indexOfFirst { it.id == id }
        if (origen == -1) return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD))
        val destino = if (direccion == Direccion.ARRIBA) origen - 1 else origen + 1
        if (destino !in actuales.indices) return Resultado.Exito(actuales)

        // Se numera de nuevo: tras sincronizar, dos pueden haber quedado con el mismo orden.
        val nuevas = actuales.toMutableList()
            .apply { add(destino, removeAt(origen)) }
            .mapIndexed { indice, especialidad -> especialidad.copy(orden = indice + 1) }
        especialidades.guardar(grupoId, nuevas.filter { it !in actuales })
        return Resultado.Exito(nuevas)
    }
}
