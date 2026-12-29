package com.naghellymoreno.yarumo.feature.personas

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.MarcarComoPaciente
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Crea una persona o edita la que indique la ruta. Los nombres de los argumentos son los de la ruta. */
@HiltViewModel
class FormularioPersonaViewModel @Inject constructor(
    argumentos: SavedStateHandle,
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
    private val crearPersona: CrearPersona,
    private val editarPersona: EditarPersona,
    private val marcarComoPaciente: MarcarComoPaciente,
) : ViewModel() {
    data class Campos(
        val nombres: String = "",
        val apellidos: String = "",
        val sexo: Sexo = Sexo.NO_ESPECIFICADO,
        val fechaNacimiento: LocalDate? = null,
        val fallecido: Boolean = false,
        val fechaFallecimiento: LocalDate? = null,
        val notas: String = "",
        val esPaciente: Boolean = false,
    )

    /** [campo] es `null` si el error no es de un campo del formulario. */
    data class ErrorFormulario(@StringRes val texto: Int, val campo: Campo? = null)

    data class Estado(
        val editando: Boolean = false,
        val cargando: Boolean = false,
        val campos: Campos = Campos(),
        /** Un paciente no vuelve a ser solo pariente desde aquí: perdería sus accesos. */
        val yaEraPaciente: Boolean = false,
        val error: ErrorFormulario? = null,
        val ocupado: Boolean = false,
        val guardada: PersonaId? = null,
    )

    /** Persona que se edita. También la recién creada, para que un reintento no la duplique. */
    private var personaId = argumentos.get<String>("personaId")?.let { PersonaId(UUID.fromString(it)) }

    private val _estado = MutableStateFlow(
        Estado(
            editando = personaId != null,
            cargando = personaId != null,
            campos = Campos(esPaciente = argumentos.get<Boolean>("comoPaciente") ?: false),
        ),
    )
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    init {
        personaId?.let(::cargar)
    }

    fun cambiar(campos: Campos) = _estado.update { it.copy(campos = campos, error = null) }

    fun guardar() {
        val actual = _estado.value
        if (actual.ocupado || actual.cargando || actual.guardada != null) return
        _estado.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            val resultado = siSePuede { guardar(actual.campos) }
            _estado.update {
                when (resultado) {
                    is Resultado.Exito -> it.copy(ocupado = false, guardada = resultado.valor)
                    is Resultado.Fallo -> it.copy(ocupado = false, error = resultado.error.aErrorFormulario())
                    null -> it.copy(ocupado = false, error = ErrorFormulario(R.string.error_guardar))
                }
            }
        }
    }

    private fun cargar(id: PersonaId) {
        viewModelScope.launch {
            val persona = siSePuede { checkNotNull(personas.observar(id).first()) }
            _estado.update {
                if (persona == null) {
                    // Sigue en "cargando": no se debe guardar encima de datos que no se leyeron.
                    it.copy(error = ErrorFormulario(R.string.error_no_encontrado))
                } else {
                    it.copy(cargando = false, campos = persona.aCampos(), yaEraPaciente = persona.esPaciente)
                }
            }
        }
    }

    private suspend fun guardar(campos: Campos): Resultado<PersonaId> {
        val sesion = checkNotNull(almacen.sesion.first()) { "No hay grupo familiar" }
        val persona = when (val resultado = crearOEditar(sesion, campos)) {
            is Resultado.Fallo -> return resultado
            is Resultado.Exito -> resultado.valor
        }
        personaId = persona.id
        if (campos.esPaciente && !persona.esPaciente) {
            val resultado = marcarComoPaciente(sesion.actor, persona.id)
            if (resultado is Resultado.Fallo) return resultado
        }
        return Resultado.Exito(persona.id)
    }

    private suspend fun crearOEditar(sesion: SesionLocal, campos: Campos): Resultado<Persona> {
        val notas = campos.notas.trim().ifEmpty { null }
        val fallecimiento = campos.fechaFallecimiento
        val id = personaId ?: return crearPersona(
            sesion.actor,
            CrearPersona.Datos(
                sesion.grupoId, campos.nombres, campos.apellidos, campos.sexo,
                campos.fechaNacimiento, campos.fallecido, fallecimiento, notas,
            ),
        )
        return editarPersona(
            sesion.actor,
            id,
            EditarPersona.Datos(
                campos.nombres, campos.apellidos, campos.sexo,
                campos.fechaNacimiento, campos.fallecido, fallecimiento, notas,
            ),
        )
    }

    private fun Persona.aCampos() = Campos(
        nombres, apellidos, sexo, fechaNacimiento, fallecido, fechaFallecimiento, notas.orEmpty(), esPaciente,
    )

    private fun ErrorDominio.aErrorFormulario() = ErrorFormulario(
        texto = texto(),
        campo = when (this) {
            is ErrorDominio.CampoObligatorio -> campo
            is ErrorDominio.FechaFutura -> campo
            ErrorDominio.FallecimientoAntesDeNacimiento -> Campo.FECHA_FALLECIMIENTO
            ErrorDominio.ProgenitorNoEsMayor -> Campo.FECHA_NACIMIENTO
            else -> null
        },
    )
}
