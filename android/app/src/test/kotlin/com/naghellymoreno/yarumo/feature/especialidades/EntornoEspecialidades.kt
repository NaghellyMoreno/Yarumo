package com.naghellymoreno.yarumo.feature.especialidades

import androidx.lifecycle.SavedStateHandle
import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarMetadatosDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.CompartirDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.CrearEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarAntecedentesPorEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.MoverEspecialidad
import com.naghellymoreno.yarumo.domain.casosdeuso.RenombrarEspecialidad
import com.naghellymoreno.yarumo.domain.falsos.AlmacenArchivosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAntecedentesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAuditoriaEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.documentos.DetalleDocumentoViewModel
import com.naghellymoreno.yarumo.feature.personas.EntornoFamilia
import com.naghellymoreno.yarumo.feature.personas.probarFamilia

/** Dos pacientes ficticios, el primero elegido, con el catálogo inicial y nada más. */
class EntornoEspecialidades(private val familia: EntornoFamilia) {
    val paciente = personaFicticia(1, esPaciente = true)
    val otroPaciente = personaFicticia(2, esPaciente = true)
    val especialidades = RepositorioEspecialidadesEnMemoria()
    val documentos = RepositorioDocumentosEnMemoria()
    val pendientes = RepositorioPendientesEnMemoria()
    val antecedentes = RepositorioAntecedentesEnMemoria(familia.personas)
    val archivos = AlmacenArchivosEnMemoria()
    val auditoria = RepositorioAuditoriaEnMemoria()
    private val almacen = familia.almacen

    fun lista() = with(familia) {
        EspecialidadesViewModel(almacen, especialidades, documentos, pendientes).alTerminarCerrar()
    }

    fun detalle(id: EspecialidadId = CARDIOLOGIA) = with(familia) {
        DetalleEspecialidadViewModel(
            SavedStateHandle(mapOf("especialidadId" to id.valor.toString())),
            almacen,
            especialidades,
            documentos,
            pendientes,
            personas,
            ListarAntecedentesPorEspecialidad(antecedentes),
            archivos,
        ).alTerminarCerrar()
    }

    fun catalogo() = with(familia) {
        CatalogoEspecialidadesViewModel(
            almacen,
            especialidades,
            documentos,
            CrearEspecialidad(especialidades, GeneradorIdSecuencial()),
            RenombrarEspecialidad(especialidades),
            MoverEspecialidad(especialidades),
            ActivarEspecialidad(especialidades),
        ).alTerminarCerrar()
    }

    fun documento(id: DocumentoId) = with(familia) {
        DetalleDocumentoViewModel(
            SavedStateHandle(mapOf("documentoId" to id.valor.toString())),
            almacen,
            documentos,
            especialidades,
            archivos,
            ActualizarMetadatosDocumento(documentos, especialidades, reloj),
            CompartirDocumento(documentos, archivos, auditoria, GeneradorIdSecuencial(), reloj),
        ).alTerminarCerrar()
    }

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

fun probarEspecialidades(prueba: suspend EntornoEspecialidades.() -> Unit) = probarFamilia {
    EntornoEspecialidades(this).apply { iniciar() }.prueba()
}
