package com.naghellymoreno.yarumo.data.repositorio

import android.database.sqlite.SQLiteException
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Provoca fallos con triggers de SQLite: si algo falla, no debe quedar nada a medias (RNF-06). */
class EscrituraAtomicaTest : PruebaDeRepositorio() {
    private val personas by lazy {
        RepositorioPersonasRoom(base.grupoFamiliarDao(), base.personaDao(), base.accesoDao(), escritura)
    }
    private val documentos by lazy {
        RepositorioDocumentosRoom(base.documentoDao(), base.tipoDocumentoDao(), escritura)
    }

    private fun hacerFallarInsercionesEn(tabla: String) = base.openHelper.writableDatabase.execSQL(
        "CREATE TRIGGER fallo BEFORE INSERT ON $tabla BEGIN SELECT RAISE(ABORT, 'fallo provocado'); END",
    )

    private fun comprobarQueFalla(escribir: suspend () -> Unit) {
        assertThrows(SQLiteException::class.java) { runBlocking { escribir() } }
    }

    @Test
    fun siFallaLaOutboxNoQuedaLaFilaNueva() = runTest {
        hacerFallarInsercionesEn("outbox")

        comprobarQueFalla { personas.guardar(ModelosFicticios.persona) }

        assertEquals(null, personas.observar(ModelosFicticios.persona.id).first())
    }

    @Test
    fun siFallaLaOutboxNoQuedaElCambio() = runTest {
        val persona = ModelosFicticios.persona
        val documento = ModelosFicticios.documento
        personas.guardar(persona)
        documentos.agregar(documento)
        hacerFallarInsercionesEn("outbox")

        comprobarQueFalla { personas.guardar(persona.copy(nombres = "Otro")) }
        comprobarQueFalla {
            documentos.actualizarMetadatos(documento.id, documento.metadatos.copy(titulo = "Otro"))
        }

        assertEquals(persona, personas.observar(persona.id).first())
        assertEquals(documento, documentos.observar(documento.id).first())
        assertEquals(2, outbox().size)
    }

    @Test
    fun siFallaElAccesoInicialNoQuedaElPacienteNiSuOutbox() = runTest {
        hacerFallarInsercionesEn("accesos")

        comprobarQueFalla { personas.guardarPaciente(ModelosFicticios.persona, ModelosFicticios.acceso) }

        assertEquals(null, personas.observar(ModelosFicticios.persona.id).first())
        assertEquals(0, outbox().size)
    }
}
