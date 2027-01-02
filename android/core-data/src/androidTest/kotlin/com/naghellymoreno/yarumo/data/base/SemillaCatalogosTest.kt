package com.naghellymoreno.yarumo.data.base

import com.naghellymoreno.yarumo.data.soporte.BaseEnMemoria
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SemillaCatalogosTest {
    @get:Rule
    val enMemoria = BaseEnMemoria()

    private val base get() = enMemoria.base

    @Test
    fun siembraLasEspecialidadesDeRf02() = runTest {
        assertEquals(
            ESPECIALIDADES_INICIALES.map { listOf(it.id.valor, it.nombre, it.orden, it.activa) },
            base.especialidadDao().observarDelGrupo(GRUPO).first().map { listOf(it.id, it.nombre, it.orden, it.activa) },
        )
    }

    @Test
    fun siembraLosTiposDeDocumentoDeRf03() = runTest {
        assertEquals(
            TIPOS_DOCUMENTO_INICIALES.map { listOf(it.id.valor, it.nombre, it.esImagenDiagnostica) },
            base.tipoDocumentoDao().observarTodos().first().map { listOf(it.id, it.nombre, it.esImagenDiagnostica) },
        )
    }

    @Test
    fun laSemillaNoSeEnviaAlServidor() = runTest {
        assertTrue(base.outboxDao().obtenerLote(100).isEmpty())
    }
}
