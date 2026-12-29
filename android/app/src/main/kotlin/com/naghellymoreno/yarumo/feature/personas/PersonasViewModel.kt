package com.naghellymoreno.yarumo.feature.personas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class FiltroPersonas { TODAS, PACIENTES, PARIENTES }

@HiltViewModel
class PersonasViewModel @Inject constructor(
    almacen: AlmacenSesion,
    personas: RepositorioPersonas,
    reloj: Reloj,
) : ViewModel() {
    data class Estado(val filtro: FiltroPersonas, val personas: List<PersonaResumen>)

    private val filtro = MutableStateFlow(FiltroPersonas.TODAS)

    /** `null` mientras se lee. */
    val estado: StateFlow<Estado?> = combine(personas.observarDeLaSesion(almacen), filtro) { todas, filtro ->
        val hoy = reloj.hoy()
        val visibles = todas.filter {
            when (filtro) {
                FiltroPersonas.TODAS -> true
                FiltroPersonas.PACIENTES -> it.esPaciente
                FiltroPersonas.PARIENTES -> !it.esPaciente
            }
        }
        Estado(filtro, visibles.map { it.resumen(hoy) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun filtrar(nuevo: FiltroPersonas) {
        filtro.value = nuevo
    }
}
