package com.naghellymoreno.yarumo.feature.pendientes

import androidx.lifecycle.SavedStateHandle
import com.naghellymoreno.yarumo.domain.casosdeuso.AgruparPendientes
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarEstadoPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearPendiente
import com.naghellymoreno.yarumo.domain.casosdeuso.EditarPendiente
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.Pendiente
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.Recordatorios
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.feature.personas.EntornoFamilia
import com.naghellymoreno.yarumo.feature.personas.probarFamilia
import kotlinx.coroutines.flow.first

/** Dos pacientes ficticios, el primero elegido. Son las 10:00 del 15 de junio de 2026 en Bogotá. */
class EntornoPendientes(private val familia: EntornoFamilia) {
    val paciente = personaFicticia(1, esPaciente = true)
    val otroPaciente = personaFicticia(2, esPaciente = true)
    val pendientes = RepositorioPendientesEnMemoria()
    val especialidades = RepositorioEspecialidadesEnMemoria()
    val recordatorios = EntornoRecordatorios(pendientes, familia.reloj)
    private val almacen = familia.almacen

    fun lista() = with(familia) {
        PendientesViewModel(
            almacen,
            pendientes,
            especialidades,
            AgruparPendientes(reloj),
            CambiarEstadoPendiente(pendientes, recordatorios.actualizar),
            reloj,
        ).alTerminarCerrar()
    }

    fun detalle(pendiente: Pendiente, accion: String? = null) = with(familia) {
        DetallePendienteViewModel(
            SavedStateHandle(mapOf("pendienteId" to pendiente.id.valor.toString(), "accion" to accion)),
            almacen,
            pendientes,
            personas,
            especialidades,
            recordatorios.repositorio,
            CambiarEstadoPendiente(pendientes, recordatorios.actualizar),
            recordatorios.cambiar,
            reloj,
        ).alTerminarCerrar()
    }

    fun formulario(
        pendiente: Pendiente? = null,
        reprogramar: Boolean = false,
        cambiar: CambiarRecordatorios = recordatorios.cambiar,
    ) = with(familia) {
        FormularioPendienteViewModel(
            SavedStateHandle(mapOf("pendienteId" to pendiente?.id?.valor?.toString(), "reprogramar" to reprogramar)),
            almacen,
            personas,
            pendientes,
            especialidades,
            CrearPendiente(
                pendientes, personas, especialidades, RepositorioDocumentosEnMemoria(), GeneradorIdSecuencial(), reloj,
            ),
            EditarPendiente(pendientes, especialidades, recordatorios.actualizar, reloj),
            cambiar,
            reloj,
        ).alTerminarCerrar()
    }

    /** Los recordatorios no se pueden guardar. */
    fun cambiarQueFalla() = CambiarRecordatorios(
        pendientes,
        object : RepositorioRecordatorios by recordatorios.repositorio {
            override suspend fun guardar(recordatorios: Recordatorios) = error("Falla ficticia")
        },
        recordatorios.actualizar,
        familia.reloj,
    )

    suspend fun antelaciones(pendiente: Pendiente) =
        recordatorios.repositorio.observar(pendiente.id).first()?.antelaciones.orEmpty()

    suspend fun cambiarRol(rol: Rol) {
        almacen.actualizar { checkNotNull(it).copy(rol = rol) }
    }

    suspend fun elegir(paciente: Persona?) {
        almacen.actualizar { checkNotNull(it).copy(ultimoPacienteId = paciente?.id) }
    }

    suspend fun iniciar() {
        familia.personas.guardar(paciente)
        familia.personas.guardar(otroPaciente)
        elegir(paciente)
    }
}

fun probarPendientes(prueba: suspend EntornoPendientes.() -> Unit) = probarFamilia {
    EntornoPendientes(this).apply { iniciar() }.prueba()
}
