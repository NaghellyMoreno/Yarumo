package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.AccesoId
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.EstadoAcceso
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import kotlinx.coroutines.flow.first

/** Convierte a una persona en paciente y deja a quien lo hace como su administrador. */
class MarcarComoPaciente(
    private val personas: RepositorioPersonas,
    private val generadorId: GeneradorId,
) {
    suspend operator fun invoke(actor: Actor, personaId: PersonaId): Resultado<Persona> {
        if (!PoliticaAcceso.puedeGestionarAccesos(actor.rol)) {
            return Resultado.Fallo(ErrorDominio.SinPermiso)
        }
        val persona = personas.observar(personaId).first()
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PERSONA))
        if (persona.esPaciente) return Resultado.Fallo(ErrorDominio.YaEsPaciente)

        val paciente = persona.copy(esPaciente = true)
        val acceso = Acceso(
            id = AccesoId(generadorId.nuevo()),
            pacienteId = paciente.id,
            usuarioId = actor.usuarioId,
            rol = Rol.ADMINISTRADOR,
            estado = EstadoAcceso.ACTIVO,
        )
        personas.guardarPaciente(paciente, acceso)
        return Resultado.Exito(paciente)
    }
}
