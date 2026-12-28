package com.naghellymoreno.yarumo.data.seguridad

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.naghellymoreno.yarumo.data.cifrado.Cifrador
import com.naghellymoreno.yarumo.domain.casosdeuso.ConfigurarPin
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.Espera
import com.naghellymoreno.yarumo.domain.seguridad.EstadoSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class AlmacenSeguridadDataStoreTest {
    @TempDir
    lateinit var carpeta: File

    private val archivo get() = File(carpeta, "seguridad.preferences_pb")

    /** Invierte los bits: basta para comprobar que el hash no se guarda tal cual. */
    private object CifradorFalso : Cifrador {
        override fun cifrar(datos: ByteArray) = ByteArray(datos.size) { datos[it].toInt().inv().toByte() }

        override fun descifrar(cifrado: ByteArray) = cifrar(cifrado)
    }

    private object CifradorSinLlave : Cifrador {
        override fun cifrar(datos: ByteArray) = error("sin llave")

        override fun descifrar(cifrado: ByteArray) = error("sin llave")
    }

    /** Abre el archivo y lo cierra al terminar, como si la app se cerrara. */
    private fun <T> conAlmacen(
        cifrador: Cifrador = CifradorFalso,
        bloque: suspend (AlmacenSeguridadDataStore) -> T,
    ): T = runBlocking {
        val trabajo = Job()
        try {
            val datos = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + trabajo)) { archivo }
            bloque(AlmacenSeguridadDataStore(datos, cifrador))
        } finally {
            trabajo.cancelAndJoin()
        }
    }

    private suspend fun crearPin(almacen: AlmacenSeguridadDataStore) =
        assertEquals(Resultado.Exito(Unit), ConfigurarPin(almacen, HashPinPbkdf2 { 1_000 })("258013"))

    @Test
    fun `empieza sin PIN y con los valores por defecto`() {
        assertEquals(EstadoSeguridad(), conAlmacen { it.estado.first() })
    }

    @Test
    fun `conserva todo al volver a abrir`() {
        val espera = Espera(30.seconds, 90.seconds, marcaDeArranque = 7)
        val guardado = conAlmacen { almacen ->
            crearPin(almacen)
            almacen.actualizar {
                it.copy(
                    huellaActiva = true,
                    tiempoBloqueo = TiempoBloqueo.UN_MINUTO,
                    permitirCapturas = true,
                    intentosFallidos = 5,
                    espera = espera,
                )
            }
        }
        val leido = conAlmacen { it.estado.first() }

        assertEquals(guardado.copy(pin = null), leido.copy(pin = null))
        assertArrayEquals(guardado.pin!!.hash, leido.pin!!.hash)
        assertArrayEquals(guardado.pin!!.sal, leido.pin!!.sal)
        assertEquals(1_000, leido.pin!!.iteraciones)
    }

    @Test
    fun `quita la espera cuando termina`() {
        conAlmacen { almacen ->
            almacen.actualizar { it.copy(espera = Espera(30.seconds, 90.seconds, 7)) }
            almacen.actualizar { it.copy(espera = null) }
        }
        assertEquals(null, conAlmacen { it.estado.first() }.espera)
    }

    @Test
    fun `ni el PIN ni su hash sin cifrar aparecen en el archivo`() {
        val hash = conAlmacen {
            crearPin(it)
            it.estado.first().pin!!.hash
        }
        // Latin-1 conserva cada byte, así que permite buscar secuencias dentro del archivo.
        val contenido = archivo.readBytes().toString(Charsets.ISO_8859_1)
        assertTrue(contenido.contains("pin_sal"))
        assertFalse(contenido.contains("258013"))
        assertFalse(contenido.contains(hash.toString(Charsets.ISO_8859_1)))
    }

    @Test
    fun `falla si el archivo está dañado y no simula una primera apertura`() {
        archivo.writeBytes(ByteArray(64) { 0xFF.toByte() })
        assertThrows(Exception::class.java) { conAlmacen { it.estado.first() } }
    }

    @Test
    fun `falla si el hash no se puede descifrar`() {
        conAlmacen { crearPin(it) }
        assertThrows(IllegalStateException::class.java) {
            conAlmacen(CifradorSinLlave) { it.estado.first() }
        }
    }
}
