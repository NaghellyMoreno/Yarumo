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

class RenombrarEspecialidad(private val especialidades: RepositorioEspecialidades) {

    suspend operator fun invoke(
        actor: Actor,
        grupoId: GrupoId,
        id: EspecialidadId,
        nombre: String,
    ): Resultado<Especialidad> {
        if (!PoliticaAcceso.puedeGestionarCatalogo(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        val catalogo = especialidades.observarDelGrupo(grupoId).first()
        val actual = catalogo.find { it.id == id }
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD))
        catalogo.errorDeNombre(nombre, propia = id)?.let { return Resultado.Fallo(it) }

        val renombrada = actual.copy(nombre = nombre.trim())
        if (renombrada != actual) especialidades.guardar(grupoId, listOf(renombrada))
        return Resultado.Exito(renombrada)
    }
}
