package com.naghellymoreno.yarumo.feature.grupo

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearGrupoFamiliar
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Decide si la app ya tiene grupo familiar o si debe pedir su nombre (primer uso). */
@HiltViewModel
class GrupoViewModel @Inject constructor(
    almacen: AlmacenSesion,
    personas: RepositorioPersonas,
    private val crearGrupo: CrearGrupoFamiliar,
) : ViewModel() {
    sealed interface Estado {
        data object Cargando : Estado

        /** No se pudo leer: se avisa en lugar de ofrecer crear otro grupo. */
        data object NoSePudoLeer : Estado

        data class PedirNombre(
            val nombre: String = "",
            @StringRes val error: Int? = null,
            val ocupado: Boolean = false,
        ) : Estado

        data object Listo : Estado
    }

    private val formulario = MutableStateFlow(Estado.PedirNombre())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val hayGrupo = almacen.sesion.flatMapLatest { sesion ->
        if (sesion == null) flowOf(false) else personas.observarGrupo(sesion.grupoId).map { it != null }
    }

    val estado: StateFlow<Estado> = combine(hayGrupo, formulario) { hay, formulario ->
        if (hay) Estado.Listo else formulario
    }
        .catch { emit(Estado.NoSePudoLeer) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)

    fun cambiarNombre(nombre: String) = formulario.update { it.copy(nombre = nombre, error = null) }

    fun crear() {
        if (formulario.value.ocupado) return
        formulario.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            val error = when (val resultado = siSePuede { crearGrupo(formulario.value.nombre) }) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.error_guardar
            }
            formulario.update { it.copy(ocupado = false, error = error) }
        }
    }
}
