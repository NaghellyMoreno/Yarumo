package com.naghellymoreno.yarumo.data.di

import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.data.base.YarumoDatabase
import com.naghellymoreno.yarumo.data.soporte.ModelosFicticios
import com.naghellymoreno.yarumo.domain.modelo.ESPECIALIDADES_INICIALES
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAccesos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAuditoria
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.File
import java.security.KeyStore
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Arma el grafo real y usa la base cifrada en los archivos privados del APK de pruebas. */
@HiltAndroidTest
class ModulosHiltTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject lateinit var base: YarumoDatabase
    @Inject lateinit var personas: RepositorioPersonas
    @Inject lateinit var filiaciones: RepositorioFiliaciones
    @Inject lateinit var accesos: RepositorioAccesos
    @Inject lateinit var especialidades: RepositorioEspecialidades
    @Inject lateinit var documentos: RepositorioDocumentos
    @Inject lateinit var pendientes: RepositorioPendientes
    @Inject lateinit var antecedentes: RepositorioAntecedentes
    @Inject lateinit var auditoria: RepositorioAuditoria
    @Inject lateinit var recordatorios: RepositorioRecordatorios
    @Inject lateinit var preferencias: AlmacenPreferencias
    @Inject lateinit var generadorId: GeneradorId

    private val carpeta = InstrumentationRegistry.getInstrumentation().targetContext.noBackupFilesDir

    @After
    fun limpiar() {
        base.close()
        carpeta.listFiles()?.filter { it.name.startsWith("yarumo.") }?.forEach(File::delete)
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("yarumo_base_local")
    }

    @Test
    fun inyectaTodoYSoloAbreLaBaseAlUsarla() = runTest {
        hilt.inject()
        assertFalse("Construir la base no debe pedir la clave", File(carpeta, "yarumo.clave").exists())

        assertEquals(ESPECIALIDADES_INICIALES, especialidades.observarDelGrupo(ModelosFicticios.grupo.id).first())
        personas.guardarPaciente(ModelosFicticios.persona, ModelosFicticios.acceso)
        assertEquals(1, accesos.observarDelPaciente(ModelosFicticios.persona.id).first().size)
        assertEquals(2, base.outboxDao().obtenerLote(10).size)
        assertEquals(7, generadorId.nuevo().version())

        assertTrue(File(carpeta, "yarumo.clave").exists())
        assertFalse("SQLite format 3" in File(carpeta, "yarumo.db").readBytes().toString(Charsets.ISO_8859_1))
    }
}
