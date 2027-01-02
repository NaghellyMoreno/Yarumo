package com.naghellymoreno.yarumo.feature.pendientes

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPendiente
import com.naghellymoreno.yarumo.domain.modelo.Actor
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.modelo.antelacionesElegibles
import com.naghellymoreno.yarumo.domain.modelo.comoTodoElDia
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.feature.personas.nombreCompleto
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Crea un pendiente del paciente elegido, o edita el de la ruta. */
@HiltViewModel
class FormularioPendienteViewModel @Inject constructor(
    argumentos: SavedStateHandle,
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
    private val pendientes: RepositorioPendientes,
    private val especialidades: RepositorioEspecialidades,
    private val crearPendiente: CrearPendiente,
    private val editarPendiente: EditarPendiente,
    private val cambiarRecordatorios: CambiarRecordatorios,
    private val reloj: Reloj,
) : ViewModel() {
    data class Campos(
        val titulo: String = "",
        val tipo: TipoPendiente = TipoPendiente.CITA,
        val especialidadId: EspecialidadId = ESPECIALIDAD_GENERAL,
        val fecha: LocalDate? = null,
        /** `null` es todo el día. */
        val hora: LocalTime? = null,
        val lugar: String = "",
        val notas: String = "",
        val estado: EstadoPendiente = EstadoPendiente.PENDIENTE,
        /** Solo al crear. Después se cambian en el detalle, donde también puede un lector. */
        val recordatorios: Set<Antelacion> = emptySet(),
    )

    data class ErrorFormulario(@StringRes val texto: Int, val campo: Campo? = null)

    enum class Cierre {
        GUARDADO,

        /** El pendiente quedó guardado: no se debe ofrecer crearlo otra vez. */
        GUARDADO_SIN_RECORDATORIOS,
    }

    data class Estado(
        val editando: Boolean,
        val reprogramando: Boolean,
        val campos: Campos = Campos(),
        val paciente: String = "",
        val especialidades: List<Especialidad> = emptyList(),
        val elegibles: List<Antelacion> = emptyList(),
        val cargado: Boolean = false,
        val ocupado: Boolean = false,
        val error: ErrorFormulario? = null,
        val cierre: Cierre? = null,
    ) {
        val puedeGuardar: Boolean get() = cargado && !ocupado && cierre == null
    }

    private val id = argumentos.get<String>("pendienteId")?.let { PendienteId(UUID.fromString(it)) }

    private val _estado = MutableStateFlow(
        Estado(editando = id != null, reprogramando = argumentos.get<Boolean>("reprogramar") ?: false),
    )
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    private var pacienteId: PersonaId? = null

    init {
        viewModelScope.launch {
            siSePuede { cargar() } ?: _estado.update { it.copy(error = ErrorFormulario(R.string.pendiente_error_cargar)) }
        }
    }

    fun cambiar(campos: Campos) = _estado.update {
        it.copy(campos = campos, elegibles = elegibles(campos), error = null)
    }

    fun guardar() {
        val actual = _estado.value
        if (!actual.puedeGuardar) return
        _estado.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            val resultado = siSePuede {
                val actor = checkNotNull(almacen.sesion.first()).actor
                if (id == null) crear(actor, actual.campos) else editar(actor, id, actual.campos)
            }
            val cierre = (resultado as? Resultado.Exito)?.let { recordar(it.valor, actual.campos) }
            _estado.update {
                it.copy(
                    ocupado = false,
                    cierre = cierre,
                    error = when (resultado) {
                        is Resultado.Exito -> null
                        is Resultado.Fallo -> resultado.error.aErrorFormulario()
                        null -> ErrorFormulario(R.string.error_guardar)
                    },
                )
            }
        }
    }

    private suspend fun cargar() {
        val sesion = checkNotNull(almacen.sesion.first())
        val pendiente = id?.let { checkNotNull(pendientes.observar(it).first()) }
        val suPaciente = checkNotNull(pendiente?.pacienteId ?: sesion.ultimoPacienteId)
        pacienteId = suPaciente
        val campos = pendiente?.aCampos() ?: Campos()
        val catalogo = especialidades.observarDelGrupo(sesion.grupoId).first()
        val nombre = personas.observar(suPaciente).first()?.nombreCompleto.orEmpty()
        _estado.update {
            it.copy(
                campos = campos,
                paciente = nombre,
                // La que ya tenía se ofrece aunque esté oculta.
                especialidades = catalogo.filter { una -> una.activa || una.id == campos.especialidadId },
                elegibles = elegibles(campos),
                cargado = true,
            )
        }
    }

    private suspend fun crear(actor: Actor, campos: Campos): Resultado<Pendiente> = crearPendiente(
        actor,
        CrearPendiente.Datos(
            pacienteId = checkNotNull(pacienteId),
            especialidadId = campos.especialidadId,
            tipo = campos.tipo,
            titulo = campos.titulo,
            fechaHora = campos.fechaHora(),
            lugar = campos.lugar,
            notas = campos.notas,
            todoElDia = campos.hora == null,
        ),
    )

    private suspend fun editar(actor: Actor, id: PendienteId, campos: Campos): Resultado<Pendiente> = editarPendiente(
        actor,
        id,
        EditarPendiente.Datos(
            especialidadId = campos.especialidadId,
            tipo = campos.tipo,
            titulo = campos.titulo,
            fechaHora = campos.fechaHora(),
            todoElDia = campos.hora == null,
            lugar = campos.lugar,
            notas = campos.notas,
            estado = campos.estado,
        ),
    )

    private suspend fun recordar(pendiente: Pendiente, campos: Campos): Cierre {
        // La fecha pudo cambiar después de elegirlos: solo cuentan los que aún se ven.
        val elegidos = campos.recordatorios.intersect(elegibles(campos).toSet())
        if (id != null || elegidos.isEmpty()) return Cierre.GUARDADO
        val resultado = siSePuede {
            cambiarRecordatorios(checkNotNull(almacen.sesion.first()).actor, pendiente.id, elegidos)
        }
        return if (resultado is Resultado.Exito) Cierre.GUARDADO else Cierre.GUARDADO_SIN_RECORDATORIOS
    }

    private fun elegibles(campos: Campos): List<Antelacion> = campos.fechaHora()?.let {
        antelacionesElegibles(it, campos.hora == null, campos.recordatorios, reloj.ahora(), reloj.zona())
    }.orEmpty()

    private fun Campos.fechaHora(): Instant? {
        val dia = fecha ?: return null
        return hora?.let { dia.atTime(it).atZone(reloj.zona()).toInstant() } ?: dia.comoTodoElDia(reloj.zona())
    }

    private fun Pendiente.aCampos(): Campos {
        val local = fechaHora?.atZone(reloj.zona())
        return Campos(
            titulo = titulo,
            tipo = tipo,
            especialidadId = especialidadId,
            fecha = local?.toLocalDate(),
            hora = local?.toLocalTime()?.takeUnless { todoElDia },
            lugar = lugar.orEmpty(),
            notas = notas.orEmpty(),
            estado = estado,
        )
    }

    private fun ErrorDominio.aErrorFormulario() =
        ErrorFormulario(texto(), (this as? ErrorDominio.CampoObligatorio)?.campo)
}
