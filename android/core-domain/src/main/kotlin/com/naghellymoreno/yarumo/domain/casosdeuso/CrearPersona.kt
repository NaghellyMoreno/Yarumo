package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Crea una persona como pariente. Para volverla paciente se usa [MarcarComoPaciente]. */
class CrearPersona(
    private val personas: RepositorioPersonas,
    private val generadorId: GeneradorId,
    private val reloj: Reloj,
) {
    data class Datos(
        val grupoId: GrupoId,
        val nombres: String,
        val apellidos: String = "",
        val sexo: Sexo = Sexo.NO_ESPECIFICADO,
        val fechaNacimiento: LocalDate? = null,
        val fallecido: Boolean = false,
        val fechaFallecimiento: LocalDate? = null,
        val notas: String? = null,
    )

    suspend operator fun invoke(actor: Actor, datos: Datos): Resultado<Persona> {
        if (!PoliticaAcceso.puedeEditar(actor.rol)) return Resultado.Fallo(ErrorDominio.SinPermiso)
        validar(datos)?.let { return Resultado.Fallo(it) }
        if (personas.observarGrupo(datos.grupoId).first() == null) {
            return Resultado.Fallo(ErrorDominio.NoEncontrado(Entidad.GRUPO))
        }

        val persona = Persona(
            id = PersonaId(generadorId.nuevo()),
            grupoId = datos.grupoId,
            nombres = datos.nombres.trim(),
            apellidos = datos.apellidos.trim(),
            sexo = datos.sexo,
            fechaNacimiento = datos.fechaNacimiento,
            fallecido = datos.fallecido,
            fechaFallecimiento = datos.fechaFallecimiento,
            esPaciente = false,
            notas = datos.notas,
        )
        personas.guardar(persona)
        return Resultado.Exito(persona)
    }

    private fun validar(datos: Datos): ErrorDominio? {
        val hoy = reloj.hoy()
        val nacimiento = datos.fechaNacimiento
        val fallecimiento = datos.fechaFallecimiento
        return when {
            datos.nombres.isBlank() -> ErrorDominio.CampoObligatorio(Campo.NOMBRES)
            nacimiento != null && nacimiento.isAfter(hoy) ->
                ErrorDominio.FechaFutura(Campo.FECHA_NACIMIENTO)
            fallecimiento == null -> null
            !datos.fallecido -> ErrorDominio.FechaFallecimientoSinFallecido
            fallecimiento.isAfter(hoy) -> ErrorDominio.FechaFutura(Campo.FECHA_FALLECIMIENTO)
            nacimiento != null && fallecimiento.isBefore(nacimiento) ->
                ErrorDominio.FallecimientoAntesDeNacimiento
            else -> null
        }
    }
}
