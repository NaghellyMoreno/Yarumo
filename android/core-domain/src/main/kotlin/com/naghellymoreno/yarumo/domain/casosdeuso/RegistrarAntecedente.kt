package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.AntecedenteId
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.Period
import kotlinx.coroutines.flow.first

class RegistrarAntecedente(
    private val antecedentes: RepositorioAntecedentes,
    private val personas: RepositorioPersonas,
    private val especialidades: RepositorioEspecialidades,
    private val documentos: RepositorioDocumentos,
    private val generadorId: GeneradorId,
    private val reloj: Reloj,
) {
    data class Datos(
        val personaId: PersonaId,
        val condicion: String,
        val especialidadId: EspecialidadId,
        val fuente: FuenteAntecedente,
        val cie10: String? = null,
        val edadDiagnostico: Int? = null,
        val causaMuerte: Boolean = false,
        val documentoId: DocumentoId? = null,
        val privado: Boolean = false,
        val notas: String? = null,
    )

    suspend operator fun invoke(actor: Actor, datos: Datos): Resultado<Antecedente> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        if (datos.privado && !PoliticaAcceso.puedeVerPrivados(actor.rol)) {
            return Resultado.Fallo(ErrorDominio.SinPermiso)
        }
        if (datos.condicion.isBlank()) {
            return Resultado.Fallo(ErrorDominio.CampoObligatorio(Campo.CONDICION))
        }
        val persona = personas.observar(datos.personaId).first()
            ?: return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.PERSONA))
        validarEdad(datos.edadDiagnostico, persona)?.let { return Resultado.Fallo(it) }
        if (especialidades.observar(datos.especialidadId).first() == null) {
            return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD))
        }
        if (datos.documentoId != null && documentos.obtenerVisible(actor, datos.documentoId) == null) {
            return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.DOCUMENTO))
        }

        val antecedente = Antecedente(
            id = AntecedenteId(generadorId.nuevo()),
            personaId = datos.personaId,
            condicion = datos.condicion.trim(),
            cie10 = datos.cie10,
            edadDiagnostico = datos.edadDiagnostico,
            especialidadId = datos.especialidadId,
            causaMuerte = datos.causaMuerte,
            fuente = datos.fuente,
            documentoId = datos.documentoId,
            privado = datos.privado,
            notas = datos.notas,
        )
        antecedentes.guardar(antecedente)
        return Resultado.Exito(antecedente)
    }

    private fun validarEdad(edad: Int?, persona: Persona): ErrorDominio? {
        if (edad == null) return null
        if (edad < 0) return ErrorDominio.EdadDiagnosticoNegativa
        val nacimiento = persona.fechaNacimiento ?: return null
        val edadPersona = Period.between(nacimiento, persona.fechaFallecimiento ?: reloj.hoy()).years
        return if (edad > edadPersona) ErrorDominio.EdadDiagnosticoMayorQueEdad else null
    }
}
