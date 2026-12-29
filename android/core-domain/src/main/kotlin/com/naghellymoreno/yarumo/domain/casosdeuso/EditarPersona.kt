package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Corrige los datos de una persona. Para volverla paciente se usa [MarcarComoPaciente]. */
class EditarPersona(
    private val personas: RepositorioPersonas,
    private val filiaciones: RepositorioFiliaciones,
    private val reloj: Reloj,
) {
    data class Datos(
        val nombres: String,
        val apellidos: String,
        val sexo: Sexo,
        val fechaNacimiento: LocalDate?,
        val fallecido: Boolean,
        val fechaFallecimiento: LocalDate?,
        val notas: String?,
    )

    suspend operator fun invoke(actor: Actor, personaId: PersonaId, datos: Datos): Resultado<Persona> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        validarDatosPersona(
            datos.nombres,
            datos.fechaNacimiento,
            datos.fallecido,
            datos.fechaFallecimiento,
            reloj.hoy(),
        )?.let { return Resultado.Fallo(it) }
        val actual = personas.observar(personaId).first()
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PERSONA))

        val editada = actual.copy(
            nombres = datos.nombres.trim(),
            apellidos = datos.apellidos.trim(),
            sexo = datos.sexo,
            fechaNacimiento = datos.fechaNacimiento,
            fallecido = datos.fallecido,
            fechaFallecimiento = datos.fechaFallecimiento,
            notas = datos.notas,
        )
        // Sin cambios no se escribe: evita un envío innecesario al sincronizar.
        if (editada == actual) return Resultado.Exito(actual)
        if (editada.fechaNacimiento != actual.fechaNacimiento && contradiceFiliaciones(editada)) {
            return Resultado.Fallo(ErrorDominio.ProgenitorNoEsMayor)
        }

        personas.guardar(editada)
        return Resultado.Exito(editada)
    }

    /** La fecha nueva debe cumplir la misma regla que se exigió al vincular. */
    private suspend fun contradiceFiliaciones(editada: Persona): Boolean {
        val nacimiento = editada.fechaNacimiento ?: return false
        val nacimientos = personas.observarDelGrupo(editada.grupoId).first().associate { it.id to it.fechaNacimiento }
        return filiaciones.observarDelGrupo(editada.grupoId).first().any { filiacion ->
            when (editada.id) {
                filiacion.hijoId -> nacimientos[filiacion.progenitorId]?.let { !it.isBefore(nacimiento) } ?: false
                filiacion.progenitorId -> nacimientos[filiacion.hijoId]?.let { !nacimiento.isBefore(it) } ?: false
                else -> false
            }
        }
    }
}
