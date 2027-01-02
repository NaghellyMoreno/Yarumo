package com.naghellymoreno.yarumo.data.preferencias

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class AlmacenPreferenciasDataStoreTest {
    @TempDir
    lateinit var carpeta: File

    /** Abre el archivo y lo cierra al terminar, como si la app se cerrara. */
    private fun <T> conAlmacen(bloque: suspend (AlmacenPreferenciasDataStore) -> T): T = runBlocking {
        val trabajo = Job()
        try {
            bloque(
                AlmacenPreferenciasDataStore(
                    PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + trabajo)) {
                        File(carpeta, "preferencias.preferences_pb")
                    },
                ),
            )
        } finally {
            trabajo.cancelAndJoin()
        }
    }

    @Test
    fun `empieza con todo desactivado`() {
        assertEquals(Preferencias(), conAlmacen { it.preferencias.first() })
    }

    @Test
    fun `conserva cada preferencia por separado al volver a abrir`() {
        val casos = listOf(
            Preferencias(recordarAjenos = true),
            Preferencias(recordatoriosPuntuales = true),
            Preferencias(ocultarGuiaFabricante = true),
        )
        casos.forEach { caso ->
            conAlmacen { almacen -> almacen.actualizar { caso } }
            assertEquals(caso, conAlmacen { it.preferencias.first() })
        }
    }
}
