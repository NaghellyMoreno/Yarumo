package com.naghellymoreno.yarumo.feature.personas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPersona
import com.naghellymoreno.yarumo.domain.casosdeuso.ElegirPaciente
import com.naghellymoreno.yarumo.domain.casosdeuso.MarcarComoPaciente
import com.naghellymoreno.yarumo.domain.casosdeuso.RegistrarPareja
import com.naghellymoreno.yarumo.domain.casosdeuso.VincularProgenitor
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.AlmacenSesionEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.RelojFijo
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAccesosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioFiliacionesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** Un grupo ficticio en memoria con todo lo que necesitan los ViewModel de personas. */
class EntornoFamilia {
    val reloj = RelojFijo()
    val almacen = AlmacenSesionEnMemoria(SesionLocal(ADMINISTRADOR.usuarioId, GRUPO.id))
    val accesos = RepositorioAccesosEnMemoria()
    val personas = RepositorioPersonasEnMemoria(accesos)
    val filiaciones = RepositorioFiliacionesEnMemoria(personas)
    val elegirPaciente = ElegirPaciente(almacen, personas)
    private val ids = GeneradorIdSecuencial()
    private val viewModels = ViewModelStore()

    fun formulario(persona: Persona? = null, comoPaciente: Boolean = false) = FormularioPersonaViewModel(
        SavedStateHandle(mapOf("personaId" to persona?.id?.valor?.toString(), "comoPaciente" to comoPaciente)),
        almacen,
        personas,
        CrearPersona(personas, ids, reloj),
        EditarPersona(personas, filiaciones, reloj),
        MarcarComoPaciente(personas, ids),
    ).alTerminarCerrar()

    fun detalle(persona: Persona) = DetallePersonaViewModel(
        SavedStateHandle(mapOf("personaId" to persona.id.valor.toString())),
        almacen,
        personas,
        filiaciones,
        reloj,
        VincularProgenitor(personas, filiaciones, ids),
        RegistrarPareja(personas, filiaciones, ids, reloj),
    ).alTerminarCerrar()

    fun <T : ViewModel> T.alTerminarCerrar(): T = also { viewModels.put(it.toString(), it) }

    fun cerrar() = viewModels.clear()
}

@OptIn(ExperimentalCoroutinesApi::class)
fun probarFamilia(prueba: suspend EntornoFamilia.() -> Unit) {
    val despachador = UnconfinedTestDispatcher()
    Dispatchers.setMain(despachador)
    try {
        runTest(despachador) {
            val entorno = EntornoFamilia()
            try {
                entorno.personas.guardarGrupo(GRUPO)
                entorno.prueba()
            } finally {
                entorno.cerrar()
            }
        }
    } finally {
        Dispatchers.resetMain()
    }
}
