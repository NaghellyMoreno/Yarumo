package com.naghellymoreno.yarumo.feature.recordatorios

import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AbrirPendienteTest {
    private val id = PendienteId(uuidFicticio(20))

    @Test
    fun `lee lo que se tocó en la notificación`() {
        AccionPendiente.entries.forEach {
            assertEquals(PendientePorAbrir(id, it), leerPendientePorAbrir("${it.name}/${id.valor}"))
        }
    }

    @Test
    fun `ignora lo que no entiende`() {
        listOf(null, "", "VER", "VER/", "VER/abc", "BORRAR/${id.valor}", "VER/${id.valor}/mas").forEach {
            assertNull(leerPendientePorAbrir(it), "$it")
        }
    }

    @Test
    fun `guarda la solicitud hasta que se abre`() {
        val viewModel = AbrirPendienteViewModel()
        val solicitud = PendientePorAbrir(id, AccionPendiente.VER)
        viewModel.recibir(solicitud)
        assertEquals(solicitud, viewModel.solicitud.value)
        viewModel.alAbrir()
        assertNull(viewModel.solicitud.value)
    }

    @Test
    fun `solo muestra la guía en fabricantes que detienen las apps`() {
        assertEquals(Fabricante.XIAOMI, fabricanteQueLimita("Xiaomi"))
        assertEquals(Fabricante.OTRO, fabricanteQueLimita("samsung"))
        assertNull(fabricanteQueLimita("Google"))
        assertNull(fabricanteQueLimita(""))
    }
}
