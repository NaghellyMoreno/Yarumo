package com.naghellymoreno.yarumo.feature.personas

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.casosdeuso.RegistrarPareja
import com.naghellymoreno.yarumo.domain.casosdeuso.VincularProgenitor
import com.naghellymoreno.yarumo.domain.modelo.Filiacion
import com.naghellymoreno.yarumo.domain.modelo.Pareja
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.ui.texto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lo que la otra persona va a ser de la que se está viendo. */
enum class TipoVinculo { PROGENITOR_BIOLOGICO, PROGENITOR_ADOPTIVO, PAREJA }

@HiltViewModel
class DetallePersonaViewModel @Inject constructor(
    private val argumentos: SavedStateHandle,
    private val almacen: AlmacenSesion,
    private val personas: RepositorioPersonas,
    filiaciones: RepositorioFiliaciones,
    private val reloj: Reloj,
    private val vincularProgenitor: VincularProgenitor,
    private val registrarPareja: RegistrarPareja,
) : ViewModel() {
    data class Progenitor(val persona: PersonaResumen, val tipo: TipoFiliacion)

    /** [quedoGuardada] es el nombre de la persona recién creada que no se pudo vincular. */
    data class Aviso(@StringRes val texto: Int, val quedoGuardada: String? = null)

    sealed interface Estado {
        data object Cargando : Estado

        data object NoExiste : Estado

        data class Detalle(
            val persona: Persona,
            val edad: Int?,
            val progenitores: List<Progenitor>,
            val hijos: List<PersonaResumen>,
            val parejas: List<PersonaResumen>,
            /** Las demás personas del grupo. No se filtran: el dominio explica por qué una no sirve. */
            val candidatas: List<PersonaResumen>,
            val aviso: Aviso? = null,
        ) : Estado
    }

    private val personaId = PersonaId(UUID.fromString(checkNotNull(argumentos.get<String>("personaId"))))
    private val aviso = MutableStateFlow<Aviso?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val estado: StateFlow<Estado> = almacen.sesion.filterNotNull().flatMapLatest { sesion ->
        combine(
            personas.observarDelGrupo(sesion.grupoId),
            filiaciones.observarDelGrupo(sesion.grupoId),
            filiaciones.observarParejasDelGrupo(sesion.grupoId),
            aviso,
            ::armar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estado.Cargando)

    fun vincular(tipo: TipoVinculo, otraId: PersonaId) = vincular(tipo, otraId, recienCreada = false)

    /** Recuerda el vínculo mientras se crea la otra persona, aunque Android cierre la app. */
    fun esperarPersonaNueva(tipo: TipoVinculo) {
        argumentos[VINCULO_EN_ESPERA] = tipo.name
    }

    /** Termina el vínculo que empezó en [esperarPersonaNueva]. */
    fun alCrearPersona(id: PersonaId) {
        val tipo = argumentos.remove<String>(VINCULO_EN_ESPERA) ?: return
        vincular(TipoVinculo.valueOf(tipo), id, recienCreada = true)
    }

    fun cerrarAviso() {
        aviso.value = null
    }

    private fun vincular(tipo: TipoVinculo, otraId: PersonaId, recienCreada: Boolean) {
        viewModelScope.launch {
            val texto = when (val resultado = siSePuede { intentar(tipo, otraId) }) {
                is Resultado.Exito -> null
                is Resultado.Fallo -> resultado.error.texto()
                null -> R.string.error_guardar
            }
            aviso.value = texto?.let {
                val otra = if (recienCreada) siSePuede { checkNotNull(personas.observar(otraId).first()) } else null
                Aviso(it, otra?.nombreCompleto)
            }
        }
    }

    private suspend fun intentar(tipo: TipoVinculo, otraId: PersonaId): Resultado<Any> {
        val actor = checkNotNull(almacen.sesion.first()) { "No hay grupo familiar" }.actor
        return when (tipo) {
            TipoVinculo.PROGENITOR_BIOLOGICO ->
                vincularProgenitor(actor, personaId, otraId, TipoFiliacion.BIOLOGICA)
            TipoVinculo.PROGENITOR_ADOPTIVO ->
                vincularProgenitor(actor, personaId, otraId, TipoFiliacion.ADOPTIVA)
            TipoVinculo.PAREJA -> registrarPareja(actor, personaId, otraId)
        }
    }

    private fun armar(
        delGrupo: List<Persona>,
        filiaciones: List<Filiacion>,
        parejas: List<Pareja>,
        aviso: Aviso?,
    ): Estado {
        val persona = delGrupo.find { it.id == personaId } ?: return Estado.NoExiste
        val hoy = reloj.hoy()
        val otras = delGrupo.filter { it.id != personaId }.map { it.resumen(hoy) }
        val porId = otras.associateBy { it.id }
        return Estado.Detalle(
            persona = persona,
            edad = persona.edad(hoy),
            progenitores = filiaciones.filter { it.hijoId == personaId }
                .mapNotNull { filiacion -> porId[filiacion.progenitorId]?.let { Progenitor(it, filiacion.tipo) } },
            hijos = filiaciones.filter { it.progenitorId == personaId }.mapNotNull { porId[it.hijoId] },
            parejas = parejas.mapNotNull {
                when (personaId) {
                    it.personaAId -> porId[it.personaBId]
                    it.personaBId -> porId[it.personaAId]
                    else -> null
                }
            }.distinct(),
            candidatas = otras,
            aviso = aviso,
        )
    }

    private companion object {
        const val VINCULO_EN_ESPERA = "vinculoEnEspera"
    }
}
