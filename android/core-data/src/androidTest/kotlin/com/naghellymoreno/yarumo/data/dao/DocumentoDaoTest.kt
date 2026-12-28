package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.DocumentoEntidad
import com.naghellymoreno.yarumo.data.soporte.CONSULTA
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.NEUROLOGIA
import com.naghellymoreno.yarumo.data.soporte.documento
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.domain.modelo.EstadoProceso
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentoDaoTest : PruebaDeDao<DocumentoEntidad>() {
    override val dao get() = base.documentoDao()
    override val fila = documento(ID)
    override val modificada = fila.copy(
        titulo = "Otro ficticio",
        privado = true,
        estadoProceso = EstadoProceso.LISTO,
        textoExtraido = "Texto",
    )

    override fun visibles(): Flow<List<DocumentoEntidad>> = dao.observarDelPaciente(id(10))
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun DocumentoEntidad.columnasSync() = sync

    @Test
    fun listaSoloLosDelPacienteDelMasRecienteAlMasAntiguo() = runTest {
        dao.insertar(documento(id(1), fechaDocumento = null))
        dao.insertar(documento(id(2), fechaDocumento = LocalDate.of(2025, 12, 31)))
        dao.insertar(documento(id(3), fechaDocumento = LocalDate.of(2026, 1, 1)))
        dao.insertar(documento(id(4), pacienteId = id(11)))

        assertEquals(listOf(id(3), id(2), id(1)), dao.observarDelPaciente(id(10)).first().map { it.id })
    }

    @Test
    fun actualizarMetadatosNoTocaElArchivoNiElEstado() = runTest {
        val original = fila.copy(estadoProceso = EstadoProceso.PROCESANDO)
        dao.insertar(original)

        assertEquals(1, cambiarMetadatos())
        assertEquals(
            original.copy(
                especialidadId = NEUROLOGIA,
                tipoId = CONSULTA,
                titulo = "Título corregido",
                fechaDocumento = null,
                parteCuerpo = "Cabeza",
                privado = true,
                sync = original.sync.copy(actualizadoEn = DESPUES, version = 2),
            ),
            dao.observar(ID).first(),
        )
    }

    @Test
    fun actualizarMetadatosDeUnDocumentoEliminadoNoCambiaNada() = runTest {
        dao.insertar(fila)
        dao.eliminar(ID, DESPUES)
        val eliminado = dao.obtenerConEliminadas(ID)

        assertEquals(0, cambiarMetadatos())
        assertEquals(eliminado, dao.obtenerConEliminadas(ID))
    }

    private suspend fun cambiarMetadatos() = dao.actualizarMetadatos(
        id = ID,
        especialidadId = NEUROLOGIA,
        tipoId = CONSULTA,
        titulo = "Título corregido",
        fechaDocumento = null,
        parteCuerpo = "Cabeza",
        privado = true,
        ahora = DESPUES,
    )
}
