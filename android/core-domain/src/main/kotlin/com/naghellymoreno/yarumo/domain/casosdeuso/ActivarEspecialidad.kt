package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import kotlinx.coroutines.flow.first

/** Muestra u oculta una especialidad. Las especialidades no se borran. */
class ActivarEspecialidad(private val especialidades: RepositorioEspecialidades) {

    suspend operator fun invoke(
        actor: Actor,
        grupoId: GrupoId,
        id: EspecialidadId,
        activa: Boolean,
    ): Resultado<Especialidad> {
        if (!PoliticaAcceso.puedeGestionarCatalogo(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        // Es la que se propone al agregar un documento.
        if (!activa && id == ESPECIALIDAD_GENERAL) {
            return Resultado.Fallo(ErrorDominio.EspecialidadGeneralObligatoria)
        }
        val actual = especialidades.observarDelGrupo(grupoId).first().find { it.id == id }
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD))

        val cambiada = actual.copy(activa = activa)
        if (cambiada != actual) especialidades.guardar(grupoId, listOf(cambiada))
        return Resultado.Exito(cambiada)
    }
}
