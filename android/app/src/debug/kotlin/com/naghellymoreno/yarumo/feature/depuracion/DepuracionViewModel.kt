package com.naghellymoreno.yarumo.feature.depuracion

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DepuracionViewModel @Inject constructor(
    private val rolElegido: RolElegido,
    private val cargador: CargadorDatosEjemplo,
) : ViewModel() {
    data class Carga(val ocupada: Boolean = false, @param:StringRes val aviso: Int? = null)

    data class Estado(val rol: Rol, val carga: Carga)

    private val carga = MutableStateFlow(Carga())

    val estado: StateFlow<Estado?> = combine(rolElegido.rol, carga, ::Estado)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun elegirRol(rol: Rol) {
        viewModelScope.launch { rolElegido.elegir(rol) }
    }

    fun cargarEjemplo() = cargar { cargador.cargar() }

    fun cargarGaleria() = cargar { cargador.cargarGaleria() }

    private fun cargar(crear: suspend () -> Boolean) {
        if (carga.value.ocupada) return
        carga.value = Carga(ocupada = true)
        viewModelScope.launch {
            val nuevos = siSePuede(crear)
            carga.update {
                Carga(
                    aviso = when (nuevos) {
                        true -> R.string.depuracion_ejemplo_listo
                        false -> R.string.depuracion_ejemplo_repetido
                        null -> R.string.depuracion_ejemplo_error
                    },
                )
            }
        }
    }
}
