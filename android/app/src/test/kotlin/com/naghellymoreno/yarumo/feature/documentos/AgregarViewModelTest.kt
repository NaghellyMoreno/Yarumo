package com.naghellymoreno.yarumo.feature.documentos

import androidx.lifecycle.SavedStateHandle
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AgregarViewModelTest {

    @Test
    fun `el archivo recibido espera aunque se cierre el proceso y se abre una vez`() = probarDocumentos {
        val guardado = SavedStateHandle()
        agregar(guardado).recibir("content://ficticio/1")
        val nuevo = agregar(guardado)
        assertEquals("content://ficticio/1", nuevo.recibido.value)
        nuevo.alAbrirRecibido()
        assertNull(agregar(guardado).recibido.value)
    }

    @Test
    fun `reconoce la foto aunque Android cierre la app con la cámara abierta`() = probarDocumentos {
        val guardado = SavedStateHandle()
        val captura = checkNotNull(agregar(guardado).nuevaCaptura())
        archivos.borradores += captura.id
        val nuevo = agregar(guardado)
        assertNull(nuevo.buscarPendiente(), "No debe abrirla mientras la cámara la escribe")
        assertEquals(captura.id, nuevo.alCerrarCamara(tomada = true))
        assertNull(nuevo.alCerrarCamara(tomada = true))
    }

    @Test
    fun `al cancelar la cámara solo abre el formulario si quedó una foto`() = probarDocumentos {
        val vm = agregar()
        assertNotNull(vm.nuevaCaptura())
        assertNull(vm.alCerrarCamara(tomada = false))
        val captura = checkNotNull(vm.nuevaCaptura())
        archivos.borradores += captura.id
        assertEquals(captura.id, vm.alCerrarCamara(tomada = false))
    }

    @Test
    fun `ofrece el borrador pendiente una sola vez y omite los documentos`() = probarDocumentos {
        val documento = documentoFicticio(9, paciente.id)
        documentos.agregar(documento)
        archivos.confirmar(documento.id)
        assertNull(agregar().buscarPendiente())

        archivos.borradores += id
        val vm = agregar()
        assertEquals(id, vm.buscarPendiente())
        assertNull(vm.buscarPendiente())
    }

    @Test
    fun `solo acepta archivos de otras apps`() {
        val paquete = "com.naghellymoreno.yarumo"
        fun acepta(esquema: String?, autoridad: String?) = esDeOtraApp(esquema, autoridad, paquete)
        assertTrue(acepta("content", "com.ficticia.correo.archivos"))
        assertTrue(acepta("content", "10@com.ficticia.correo"))
        assertFalse(acepta("file", ""))
        assertFalse(acepta("content", null))
        assertFalse(acepta("content", "$paquete.archivos"))
        assertFalse(acepta("content", "0@$paquete.archivos"))
        assertFalse(acepta("https", "ficticio.com"))
    }
}
