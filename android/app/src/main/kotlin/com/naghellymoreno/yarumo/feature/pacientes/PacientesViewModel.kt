package com.naghellymoreno.yarumo.feature.pacientes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.domain.casosdeuso.ElegirPaciente
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.feature.personas.PersonaResumen
import com.naghellymoreno.yarumo.feature.personas.observarDeLaSesion
import com.naghellymoreno.yarumo.feature.personas.resumen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pacientes del grupo y cuál está elegido. Lo usan el selector y el inicio del paciente. */
@HiltViewModel
class PacientesViewModel @Inject constructor(
    almacen: AlmacenSesion,
    personas: RepositorioPersonas,
    reloj: Reloj,
    private val elegirPaciente: ElegirPaciente,
) : ViewModel() {
    data class Estado(
        val pacientes: List<PersonaResumen>,
        val elegidoId: PersonaId?,
        val errorAlElegir: Boolean = false,
    ) {
        /** `null` si nunca se ha elegido uno o si ya no está en la lista. */
        val elegido: PersonaResumen? get() = pacientes.find { it.id == elegidoId }
    }

    private val errorAlElegir = MutableStateFlow(false)

    /** `null` mientras se lee. */
    val estado: StateFlow<Estado?> = combine(
        personas.observarDeLaSesion(almacen),
        almacen.sesion,
        errorAlElegir,
    ) { todas, sesion, error ->
        val hoy = reloj.hoy()
        Estado(todas.filter { it.esPaciente }.map { it.resumen(hoy) }, sesion?.ultimoPacienteId, error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [alElegir] se llama cuando ya quedó guardado, para no mostrar un instante al paciente anterior. */
    fun elegir(id: PersonaId, alElegir: () -> Unit = {}) {
        viewModelScope.launch {
            val elegido = siSePuede { elegirPaciente(id) } is Resultado.Exito
            errorAlElegir.value = !elegido
            if (elegido) alElegir()
        }
    }
}
