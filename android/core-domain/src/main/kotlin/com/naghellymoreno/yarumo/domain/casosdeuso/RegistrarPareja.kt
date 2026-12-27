package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import com.naghellymoreno.yarumo.domain.modelo.ParejaId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.LocalDate
import kotlinx.coroutines.flow.first

class RegistrarPareja(
    private val personas: RepositorioPersonas,
    private val filiaciones: RepositorioFiliaciones,
    private val generadorId: GeneradorId,
    private val reloj: Reloj,
) {
    suspend operator fun invoke(
        actor: Actor,
        personaAId: PersonaId,
        personaBId: PersonaId,
        desde: LocalDate? = null,
        hasta: LocalDate? = null,
    ): Resultado<Pareja> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        if (personaAId == personaBId) return Resultado.Fallo(ErrorDominio.MismaPersona)
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            return Resultado.Fallo(ErrorDominio.FinAntesDeInicio)
        }
        val personaA = personas.observar(personaAId).first()
        val personaB = personas.observar(personaBId).first()
        if (personaA == null || personaB == null) {
            return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PERSONA))
        }
        if (personaA.grupoId != personaB.grupoId) return Resultado.Fallo(ErrorDominio.GruposDistintos)

        val pareja = Pareja(ParejaId(generadorId.nuevo()), personaAId, personaBId, desde, hasta)
        val hoy = reloj.hoy()
        val repetida = pareja.estaVigente(hoy) &&
            filiaciones.observarParejasDelGrupo(personaA.grupoId).first()
                .any { it.une(personaAId, personaBId) && it.estaVigente(hoy) }
        if (repetida) return Resultado.Fallo(ErrorDominio.ParejaVigenteRepetida)

        filiaciones.guardarPareja(pareja)
        return Resultado.Exito(pareja)
    }
}
