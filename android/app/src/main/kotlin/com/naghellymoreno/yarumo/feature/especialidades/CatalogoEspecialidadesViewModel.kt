package com.naghellymoreno.yarumo.feature.especialidades

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad.Direccion
import com.naghellymoreno.yarumo.domain.casosdeuso.RenombrarEspecialidad
import com.naghellymoreno.yarumo.domain.modelo.Especialidad
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.politica.PoliticaAcceso
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Gestión del catálogo del grupo. Solo entrega las especialidades a un administrador. */
@HiltViewModel
class CatalogoEspecialidadesViewModel @Inject constructor(
    private val almacen: AlmacenSesion,
    especialidades: RepositorioEspecialidades,
    documentos: RepositorioDocumentos,
    private val crearEspecialidad: CrearEspecialidad,
    private val renombrarEspecialidad: RenombrarEspecialidad,
    private val moverEspecialidad: MoverEspecialidad,
    private val activarEspecialidad: ActivarEspecialidad,
) : ViewModel() {
    /** Nombre que se está escribiendo. [id] es `null` si la especialidad es nueva. */
    data class Edicion(val id: EspecialidadId?, val nombre: String, @param:StringRes val error: Int? = null)

    sealed interface Estado {
        data object Cargando : Estado

        data object SinPermiso : Estado

        data class Catalogo(
            val especialidades: List<Especialidad>,
            /** Cuántos documentos del paciente elegido hay en cada una, para avisar antes de ocultarla. */
            val documentos: Map<EspecialidadId, Int>,
            val edicion: Edicion? = null,
            @param:StringRes val error: Int? = null,
        ) : Estado
    }

    private data class Interaccion(
        val edicion: Edicion? = null,
        @param:StringRes val error: Int? = null,
        val ocupado: Boolean = false,
    )

    private val interaccion = MutableStateFlow(Interaccion())

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = almacen.sesion.filterNotNull().flatMapLatest { sesion ->
        if (!PoliticaAcceso.puedeGestionarCatalogo(sesion.rol)) return@flatMapLatest flowOf(Estado.SinPermiso)
        combine(
            especialidades.observarDelGrupo(sesion.grupoId),
            sesion.ultimoPacienteId?.let(documentos::observarDelPaciente) ?: flowOf(emptyList()),
            interaccion,
        ) { catalogo, susDocumentos, actual ->
            Estado.Catalogo(
                especialidades = catalogo,
                documentos = susDocumentos.groupingBy { it.metadatos.especialidadId }.eachCount(),
                edicion = actual.edicion,
                error = actual.error,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)

    /** Empieza a renombrar [especialidad], o a crear una si es `null`. */
    fun editar(especialidad: Especialidad?) =
        interaccion.update { it.copy(edicion = Edicion(especialidad?.id, especialidad?.nombre.orEmpty()), error = null) }

    fun escribir(nombre: String) =
        interaccion.update { it.copy(edicion = it.edicion?.copy(nombre = nombre, error = null)) }

    fun cancelarEdicion() = interaccion.update { it.copy(edicion = null) }

    fun guardarEdicion() {
        val edicion = interaccion.value.edicion ?: return
        ejecutar(
            accion = { sesion ->
                if (edicion.id == null) {
                    crearEspecialidad(sesion.actor, sesion.grupoId, edicion.nombre)
                } else {
                    renombrarEspecialidad(sesion.actor, sesion.grupoId, edicion.id, edicion.nombre)
                }
            },
            alTerminar = { error -> copy(edicion = if (error == null) null else this.edicion?.copy(error = error)) },
        )
    }

    fun mover(id: EspecialidadId, direccion: Direccion) =
        ejecutar({ moverEspecialidad(it.actor, it.grupoId, id, direccion) })

    fun activar(id: EspecialidadId, activa: Boolean) =
        ejecutar({ activarEspecialidad(it.actor, it.grupoId, id, activa) })

    /** Una acción a la vez: cada una parte del orden que dejó la anterior. */
    private fun ejecutar(
        accion: suspend (SesionLocal) -> Resultado<Any>,
        alTerminar: Interaccion.(error: Int?) -> Interaccion = { copy(error = it) },
    ) {
        if (interaccion.value.ocupado) return
        interaccion.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            val error = when (val resultado = siSePuede { accion(checkNotNull(almacen.sesion.first())) }) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.error_guardar
            }
            interaccion.update { it.alTerminar(error).copy(ocupado = false) }
        }
    }
}
