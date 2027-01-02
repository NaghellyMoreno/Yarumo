package com.naghellymoreno.yarumo.feature.documentos

import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.LABORATORIO
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDAD_GENERAL
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TIPO_DOCUMENTO_OTRO
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import com.naghellymoreno.yarumo.feature.documentos.FormularioDocumentoViewModel.Cierre
import com.naghellymoreno.yarumo.feature.documentos.FormularioDocumentoViewModel.ErrorFormulario
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FormularioDocumentoViewModelTest {

    @Test
    fun `se puede guardar sin cambiar nada`() = probarDocumentos {
        val vm = formulario()
        val campos = vm.estado.value.campos
        assertEquals(paciente.id, campos.pacienteId)
        assertEquals(hoy, campos.fecha)
        assertEquals(ESPECIALIDAD_GENERAL, campos.especialidadId)
        assertEquals(TIPO_DOCUMENTO_OTRO, campos.tipoId)
        assertFalse(campos.privado)

        repeat(2) { vm.guardar("Documento de hoy") }
        assertEquals(Cierre.GUARDADO, vm.estado.value.cierre)
        val documento = documentos.todos.single()
        assertEquals(id, documento.id)
        assertEquals("Documento de hoy", documento.metadatos.titulo)
        assertEquals(EstadoProceso.GUARDADO_LOCAL, documento.estadoProceso)
        assertEquals(ADMINISTRADOR.usuarioId, documento.creadoPor)
        assertEquals(setOf(id), archivos.confirmados)
    }

    @Test
    fun `guarda lo que se cambió`() = probarDocumentos {
        val vm = formulario()
        val tipo = TIPOS_DOCUMENTO_INICIALES.first().id
        vm.cambiar(
            vm.estado.value.campos.copy(
                pacienteId = otroPaciente.id, tipoId = tipo, fecha = hoy.minusYears(2), privado = true,
            ),
        )
        vm.guardar("Radiografía ficticia")
        val documento = documentos.todos.single()
        assertEquals(otroPaciente.id, documento.pacienteId)
        assertEquals(tipo, documento.metadatos.tipoId)
        assertEquals(hoy.minusYears(2), documento.metadatos.fechaDocumento)
        assertTrue(documento.metadatos.privado)
    }

    @Test
    fun `propone el nombre del PDF como título`() = probarDocumentos {
        archivos.nombreOriginal = "Hemograma ficticio"
        assertEquals("Hemograma ficticio", formulario().estado.value.campos.titulo)
    }

    @Test
    fun `muestra cada validación y conserva el borrador`() = probarDocumentos {
        val vm = formulario()
        vm.guardar(" ")
        assertEquals(ErrorFormulario(R.string.error_titulo_obligatorio, Campo.TITULO), vm.estado.value.error)
        vm.cambiar(vm.estado.value.campos.copy(fecha = hoy.plusDays(1)))
        assertNull(vm.estado.value.error)
        vm.guardar("Título")
        assertEquals(ErrorFormulario(R.string.error_fecha_futura, Campo.FECHA_DOCUMENTO), vm.estado.value.error)
        assertTrue(documentos.todos.isEmpty())
        assertEquals(setOf(id), archivos.borradores)
    }

    @Test
    fun `si falla la base se puede reintentar sin perder el archivo`() = probarDocumentos {
        documentos.fallarAlAgregar = true
        val vm = formulario()
        vm.guardar("Título")
        assertEquals(ErrorFormulario(R.string.error_guardar), vm.estado.value.error)
        documentos.fallarAlAgregar = false
        vm.guardar("Título")
        assertEquals(Cierre.GUARDADO, vm.estado.value.cierre)
        assertEquals(setOf(id), archivos.confirmados)
    }

    @Test
    fun `explica por qué no se pudo traer el archivo y no deja guardar`() = probarDocumentos {
        val casos = mapOf(
            ErrorDominio.ArchivoMuyGrande(1) to R.string.error_archivo_muy_grande,
            ErrorDominio.FormatoNoPermitido to R.string.error_formato_no_permitido,
            ErrorDominio.EspacioInsuficiente to R.string.error_espacio_insuficiente,
            ErrorDominio.ArchivoIlegible to R.string.error_archivo_ilegible,
            ErrorDominio.ArchivoVacio to R.string.error_archivo_vacio,
        )
        casos.forEach { (error, texto) ->
            archivos.error = error
            val vm = formulario()
            assertEquals(texto, vm.estado.value.errorArchivo)
            vm.guardar("Título")
        }
        assertTrue(documentos.todos.isEmpty())
    }

    @Test
    fun `una foto de la cámara se puede reintentar tras liberar espacio`() = probarDocumentos {
        archivos.error = ErrorDominio.EspacioInsuficiente
        val vm = formulario(origen = null)
        assertTrue(vm.estado.value.unicaCopia)
        archivos.error = null
        vm.reintentar()
        assertNull(vm.estado.value.errorArchivo)
        assertTrue(vm.estado.value.puedeGuardar)
    }

    @Test
    fun `descartar borra solo el borrador`() = probarDocumentos {
        val vm = formulario()
        vm.descartar()
        assertEquals(Cierre.DESCARTADO, vm.estado.value.cierre)
        assertTrue(archivos.borradores.isEmpty())
        vm.guardar("Título")
        assertTrue(documentos.todos.isEmpty())
    }

    @Test
    fun `después de guardar no se puede descartar`() = probarDocumentos {
        val vm = formulario()
        vm.guardar("Título")
        vm.descartar()
        assertEquals(setOf(id), archivos.confirmados)
    }

    @Test
    fun `la parte del cuerpo solo se pide y se guarda en imágenes diagnósticas`() = probarDocumentos {
        val anterior = documentoFicticio(10, paciente.id)
        documentos.agregar(anterior.copy(metadatos = anterior.metadatos.copy(parteCuerpo = "Tórax")))
        val radiografia = TIPOS_DOCUMENTO_INICIALES.first { it.esImagenDiagnostica }.id
        val viewModel = formulario()
        assertEquals(listOf("Tórax"), viewModel.estado.value.opciones.partesCuerpo)
        assertFalse(viewModel.estado.value.pideParteCuerpo)

        viewModel.cambiar(viewModel.estado.value.campos.copy(tipoId = radiografia, parteCuerpo = " Rodilla "))
        assertTrue(viewModel.estado.value.pideParteCuerpo)
        viewModel.guardar("Uno")
        assertEquals("Rodilla", documentos.todos.single { it.id == id }.metadatos.parteCuerpo)
    }

    @Test
    fun `si se cambia a otro tipo no guarda la parte del cuerpo ya escrita`() = probarDocumentos {
        val viewModel = formulario()
        viewModel.cambiar(viewModel.estado.value.campos.copy(tipoId = LABORATORIO, parteCuerpo = "Rodilla"))
        viewModel.guardar("Uno")
        assertEquals(null, documentos.todos.single().metadatos.parteCuerpo)
    }
}
