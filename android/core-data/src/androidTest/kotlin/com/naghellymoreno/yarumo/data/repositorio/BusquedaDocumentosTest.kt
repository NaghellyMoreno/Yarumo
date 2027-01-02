package com.naghellymoreno.yarumo.data.repositorio

import com.naghellymoreno.yarumo.data.soporte.CARDIOLOGIA
import com.naghellymoreno.yarumo.data.soporte.CONSULTA
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.LABORATORIO
import com.naghellymoreno.yarumo.data.soporte.NEUROLOGIA
import com.naghellymoreno.yarumo.data.soporte.documento
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.domain.modelo.DocumentoId
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.FiltroDocumentos
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.TIPOS_DOCUMENTO_INICIALES
import com.naghellymoreno.yarumo.domain.modelo.TipoDocumentoId
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Filtros y búsqueda con el SQL y el índice FTS reales. Todos los documentos son inventados. */
class BusquedaDocumentosTest : PruebaDeRepositorio() {
    private val repositorio by lazy {
        RepositorioDocumentosRoom(base.documentoDao(), base.tipoDocumentoDao(), escritura)
    }
    private val radiografia = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == "Radiografía" }.id.valor
    private val resonancia = TIPOS_DOCUMENTO_INICIALES.first { it.nombre == "Resonancia" }.id.valor

    /** Del más reciente al más antiguo: 1, 2, 3, 4 (privado) y 5 (sin fecha). */
    @Before
    fun llenar() = runBlocking {
        insertar(1, "Control de tórax", radiografia, CARDIOLOGIA, "2026-05-01", "Tórax")
        insertar(2, "Estudio cerebral", resonancia, NEUROLOGIA, "2026-04-01", "Cabeza")
        insertar(3, "Perfil lipídico", LABORATORIO, CARDIOLOGIA, "2026-03-01", texto = "Colesterol total normal")
        insertar(4, "Control privado", radiografia, CARDIOLOGIA, "2026-02-01", "TORAX ", privado = true)
        insertar(5, "Nota vieja", CONSULTA, NEUROLOGIA, null, "Rodilla")
        base.documentoDao().insertar(documento(id(6), pacienteId = id(11)).copy(titulo = "Control ajeno"))
        insertar(7, "Control eliminado", radiografia, CARDIOLOGIA, "2026-06-01", "Codo")
        base.documentoDao().eliminar(id(7), DESPUES)
        Unit
    }

    private suspend fun insertar(
        numero: Long,
        titulo: String,
        tipo: UUID,
        especialidad: UUID,
        fecha: String?,
        parte: String? = null,
        texto: String? = null,
        privado: Boolean = false,
    ) = base.documentoDao().insertar(
        documento(id(numero), fechaDocumento = fecha?.let(LocalDate::parse)).copy(
            titulo = titulo,
            tipoId = tipo,
            especialidadId = especialidad,
            parteCuerpo = parte,
            textoExtraido = texto,
            privado = privado,
        ),
    )

    private suspend fun buscar(filtro: FiltroDocumentos, conPrivados: Boolean = true): List<Long> =
        repositorio.buscar(PACIENTE, filtro, conPrivados).first().map { it.id.valor.leastSignificantBits }

    private suspend fun buscar(texto: String) = buscar(FiltroDocumentos(texto = texto))

    @Test
    fun sinFiltrosListaLosDelPacienteDelMasRecienteAlMasAntiguo() = runTest {
        assertEquals(listOf(1L, 2, 3, 4, 5), buscar(FiltroDocumentos()))
    }

    @Test
    fun buscaEnTituloTipoYTextoSinTildesNiMayusculas() = runTest {
        assertEquals(listOf(1L), buscar("TORAX"))
        assertEquals("Por el comienzo de la palabra", listOf(3L), buscar("lipi"))
        assertEquals("Solo está en el tipo", listOf(1L, 4L), buscar("radiografia"))
        assertEquals("Solo está en el texto extraído", listOf(3L), buscar("Colestérol"))
        assertEquals("Una en el título y otra en el tipo", listOf(1L), buscar("tórax radiografía"))
        assertEquals(emptyList<Long>(), buscar("tórax resonancia"))
        assertEquals(emptyList<Long>(), buscar("inexistente"))
    }

    @Test
    fun losSignosYOperadoresDeFtsNoRompenLaBusqueda() = runTest {
        listOf("\"", "*", "tor\"ax*", "NEAR", "a OR b", "titulo:control", "-tórax", "' OR 1=1 --", "(").forEach {
            buscar(it)
        }
        assertEquals("Solo signos equivale a no buscar", 5, buscar("*\"").size)
        assertEquals(emptyList<Long>(), buscar("near"))
    }

    @Test
    fun elIndiceSigueLosCambiosDelTitulo() = runTest {
        val metadatos = repositorio.observar(DocumentoId(id(3))).first()!!.metadatos
        repositorio.actualizarMetadatos(
            DocumentoId(id(3)),
            metadatos.copy(titulo = "Examen de sangre"),
        )
        assertEquals(listOf(3L), buscar("sangre"))
        assertEquals(emptyList<Long>(), buscar("lipídico"))
        assertEquals("El texto extraído se conserva", listOf(3L), buscar("colesterol"))
    }

    @Test
    fun filtraPorTipoEspecialidadYLosCruza() = runTest {
        val tipos = setOf(TipoDocumentoId(radiografia), TipoDocumentoId(LABORATORIO))
        assertEquals(listOf(1L, 3L, 4L), buscar(FiltroDocumentos(tipos = tipos)))
        val neurologia = setOf(EspecialidadId(NEUROLOGIA))
        assertEquals(listOf(2L, 5L), buscar(FiltroDocumentos(especialidades = neurologia)))
        assertEquals(emptyList<Long>(), buscar(FiltroDocumentos(tipos = tipos, especialidades = neurologia)))
    }

    @Test
    fun elRangoIncluyeSusExtremosYDejaPorFueraLosSinFecha() = runTest {
        val abril = LocalDate.parse("2026-04-01")
        val marzo = LocalDate.parse("2026-03-01")
        assertEquals(listOf(1L, 2L), buscar(FiltroDocumentos(desde = abril)))
        assertEquals(listOf(3L, 4L), buscar(FiltroDocumentos(hasta = marzo)))
        assertEquals(listOf(2L, 3L), buscar(FiltroDocumentos(desde = marzo, hasta = abril)))
    }

    @Test
    fun laParteDelCuerpoNoDistingueTildesNiMayusculas() = runTest {
        listOf("torax", "TÓRAX", "Tórax").forEach {
            assertEquals(it, listOf(1L, 4L), buscar(FiltroDocumentos(partesCuerpo = setOf(it))))
        }
        assertEquals(listOf(2L, 5L), buscar(FiltroDocumentos(partesCuerpo = setOf("Cabeza", "rodilla"))))
        assertEquals(emptyList<Long>(), buscar(FiltroDocumentos(partesCuerpo = setOf("Codo"))))
    }

    @Test
    fun imagenesDiagnosticasSeCruzaConElTipo() = runTest {
        assertEquals(listOf(1L, 2L, 4L), buscar(FiltroDocumentos(soloImagenDiagnostica = true)))
        fun conTipo(tipo: UUID) = FiltroDocumentos(tipos = setOf(TipoDocumentoId(tipo)), soloImagenDiagnostica = true)
        assertEquals(listOf(2L), buscar(conTipo(resonancia)))
        assertEquals(emptyList<Long>(), buscar(conTipo(LABORATORIO)))
    }

    @Test
    fun todosLosFiltrosJuntos() = runTest {
        val filtro = FiltroDocumentos(
            texto = "control",
            tipos = setOf(TipoDocumentoId(radiografia)),
            especialidades = setOf(EspecialidadId(CARDIOLOGIA)),
            desde = LocalDate.parse("2026-01-01"),
            hasta = LocalDate.parse("2026-12-31"),
            partesCuerpo = setOf("torax"),
            soloImagenDiagnostica = true,
        )
        assertEquals(listOf(1L, 4L), buscar(filtro))
    }

    @Test
    fun sinPermisoNoSalenLosPrivadosNiSusPartesDelCuerpo() = runTest {
        assertEquals(listOf(1L), buscar(FiltroDocumentos(texto = "control"), conPrivados = false))
        insertar(8, "Otro privado", radiografia, CARDIOLOGIA, null, "Mano", privado = true)
        assertEquals(
            listOf("Cabeza", "Rodilla", "Tórax"),
            repositorio.observarPartesCuerpo(PACIENTE, conPrivados = false).first(),
        )
        assertEquals(
            listOf("Cabeza", "Mano", "Rodilla", "TORAX"),
            repositorio.observarPartesCuerpo(PACIENTE, conPrivados = true).first(),
        )
    }

    private companion object {
        val PACIENTE = PersonaId(id(10))
    }
}
