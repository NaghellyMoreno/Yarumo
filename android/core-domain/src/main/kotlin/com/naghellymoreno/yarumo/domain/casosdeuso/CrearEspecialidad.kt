package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import kotlinx.coroutines.flow.first

/** Agrega una especialidad propia del grupo, al final del catálogo. */
class CrearEspecialidad(
    private val especialidades: RepositorioEspecialidades,
    private val generadorId: GeneradorId,
) {
    suspend operator fun invoke(actor: Actor, grupoId: GrupoId, nombre: String): Resultado<Especialidad> {
        if (!PoliticaAcceso.puedeGestionarCatalogo(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val catalogo = especialidades.observarDelGrupo(grupoId).first()
        catalogo.errorDeNombre(nombre)?.let { return Resultado.Fallo(it) }

        val nueva = Especialidad(
            id = EspecialidadId(generadorId.nuevo()),
            nombre = nombre.trim(),
            orden = (catalogo.maxOfOrNull { it.orden } ?: 0) + 1,
            grupoId = grupoId,
        )
        especialidades.guardar(grupoId, listOf(nueva))
        return Resultado.Exito(nueva)
    }
}
