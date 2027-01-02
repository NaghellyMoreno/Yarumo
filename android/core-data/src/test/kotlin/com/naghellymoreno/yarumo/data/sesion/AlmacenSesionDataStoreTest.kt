package com.naghellymoreno.yarumo.data.sesion

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class AlmacenSesionDataStoreTest {
    @TempDir
    lateinit var carpeta: File

    private val archivo get() = File(carpeta, "sesion.preferences_pb")
    private val sesion = SesionLocal(UsuarioId(UUID(1, 1)), GrupoId(UUID(1, 2)), PersonaId(UUID(1, 3)))

    private val rol = MutableStateFlow(Rol.ADMINISTRADOR)

    /** Abre el archivo y lo cierra al terminar, como si la app se cerrara. */
    private fun <T> conAlmacen(bloque: suspend (AlmacenSesionDataStore) -> T): T = runBlocking {
        val trabajo = Job()
        try {
            bloque(
                AlmacenSesionDataStore(
                    PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + trabajo)) { archivo },
                    object : FuenteRol {
                        override val rol = this@AlmacenSesionDataStoreTest.rol
                    },
                ),
            )
        } finally {
            trabajo.cancelAndJoin()
        }
    }

    @Test
    fun `empieza sin sesión`() {
        assertNull(conAlmacen { it.sesion.first() })
    }

    @Test
    fun `conserva la sesión al volver a abrir`() {
        assertEquals(sesion, conAlmacen { almacen -> almacen.actualizar { sesion } })
        assertEquals(sesion, conAlmacen { it.sesion.first() })
    }

    @Test
    fun `olvida el último paciente`() {
        conAlmacen { almacen ->
            almacen.actualizar { sesion }
            almacen.actualizar { it!!.copy(ultimoPacienteId = null) }
        }
        assertEquals(sesion.copy(ultimoPacienteId = null), conAlmacen { it.sesion.first() })
    }

    @Test
    fun `el rol viene de la fuente y nunca se guarda`() {
        conAlmacen { almacen -> almacen.actualizar { sesion.copy(rol = Rol.LECTOR) } }
        assertEquals(Rol.ADMINISTRADOR, conAlmacen { it.sesion.first() }?.rol)

        rol.value = Rol.COLABORADOR
        assertEquals(Rol.COLABORADOR, conAlmacen { it.sesion.first() }?.actor?.rol)
    }

    @Test
    fun `falla si el archivo está dañado y no simula un primer uso`() {
        archivo.writeBytes(ByteArray(64) { 0xFF.toByte() })
        assertThrows(Exception::class.java) { conAlmacen { it.sesion.first() } }
    }
}
