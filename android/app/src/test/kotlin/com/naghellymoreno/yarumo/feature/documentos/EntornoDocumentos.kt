package com.naghellymoreno.yarumo.feature.documentos

import androidx.lifecycle.SavedStateHandle
import com.naghellymoreno.yarumo.domain.casosdeuso.AgregarDocumento
import com.naghellymoreno.yarumo.domain.casosdeuso.BuscarBorrador
import com.naghellymoreno.yarumo.domain.casosdeuso.BuscarDocumentos
import com.naghellymoreno.yarumo.domain.casosdeuso.DescartarBorrador
import com.naghellymoreno.yarumo.domain.casosdeuso.ListarPartesCuerpo
import com.naghellymoreno.yarumo.domain.casosdeuso.PrepararArchivo
import com.naghellymoreno.yarumo.domain.falsos.AlmacenArchivosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.GeneradorIdSecuencial
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.Persona
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.archivos.GaleriaViewModel
import com.naghellymoreno.yarumo.feature.personas.EntornoFamilia
import com.naghellymoreno.yarumo.feature.personas.probarFamilia
import com.naghellymoreno.yarumo.feature.visor.VisorViewModel

/** Dos pacientes ficticios, el primero elegido, y los archivos en memoria. */
class EntornoDocumentos(private val familia: EntornoFamilia) {
    val almacen = familia.almacen
    val hoy = familia.reloj.hoy()
    val paciente = personaFicticia(1, esPaciente = true)
    val otroPaciente = personaFicticia(2, esPaciente = true)
    val documentos = RepositorioDocumentosEnMemoria()
    val archivos = AlmacenArchivosEnMemoria()
    val id = DocumentoId(uuidFicticio(50))

    fun formulario(origen: String? = "content://ficticio/1", recuperado: Boolean = false) = with(familia) {
        FormularioDocumentoViewModel(
            SavedStateHandle(
                mapOf("documentoId" to id.valor.toString(), "origen" to origen, "recuperado" to recuperado),
            ),
            almacen,
            personas,
            documentos,
            RepositorioEspecialidadesEnMemoria(),
            archivos,
            PrepararArchivo(archivos),
            AgregarDocumento(documentos, personas, RepositorioEspecialidadesEnMemoria(), archivos, reloj),
            DescartarBorrador(documentos, archivos),
            ListarPartesCuerpo(documentos),
            reloj,
        ).alTerminarCerrar()
    }

    fun agregar(guardado: SavedStateHandle = SavedStateHandle()) = with(familia) {
        AgregarViewModel(guardado, GeneradorIdSecuencial(), archivos, BuscarBorrador(documentos, archivos))
            .alTerminarCerrar()
    }

    fun galeria() = with(familia) {
        GaleriaViewModel(
            almacen,
            documentos,
            RepositorioEspecialidadesEnMemoria(),
            BuscarDocumentos(documentos),
            ListarPartesCuerpo(documentos),
            archivos,
        ).alTerminarCerrar()
    }

    fun visor() = with(familia) {
        VisorViewModel(SavedStateHandle(mapOf("documentoId" to id.valor.toString())), almacen, documentos, archivos)
            .alTerminarCerrar()
    }

    suspend fun cambiarRol(rol: Rol) {
        almacen.actualizar { checkNotNull(it).copy(rol = rol) }
    }

    suspend fun elegir(paciente: Persona) {
        familia.elegirPaciente(paciente.id)
    }

    suspend fun iniciar() {
        familia.personas.guardar(paciente)
        familia.personas.guardar(otroPaciente)
        elegir(paciente)
    }
}

fun probarDocumentos(prueba: suspend EntornoDocumentos.() -> Unit) = probarFamilia {
    EntornoDocumentos(this).apply { iniciar() }.prueba()
}
