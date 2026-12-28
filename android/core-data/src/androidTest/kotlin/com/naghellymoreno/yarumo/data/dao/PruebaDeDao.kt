package com.naghellymoreno.yarumo.data.dao

import android.database.sqlite.SQLiteConstraintException
import com.naghellymoreno.yarumo.data.base.YarumoDatabase
import com.naghellymoreno.yarumo.data.entidad.ColumnasSync
import com.naghellymoreno.yarumo.data.soporte.BaseEnMemoria
import com.naghellymoreno.yarumo.data.soporte.CREACION
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.id
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Lo que debe cumplir el DAO de toda tabla sincronizable. Cada DAO agrega sus propios filtros. */
abstract class PruebaDeDao<T : Any> {
    @get:Rule
    val enMemoria = BaseEnMemoria()

    protected val base: YarumoDatabase get() = enMemoria.base

    protected abstract val dao: EscrituraDao<T>

    /** La misma fila que [modificada], antes del cambio. */
    protected abstract val fila: T
    protected abstract val modificada: T

    /** La lectura que usan los repositorios, donde debe aparecer [fila]. */
    protected abstract fun visibles(): Flow<List<T>>
    protected abstract suspend fun obtenerConEliminadas(id: UUID): T?
    protected abstract suspend fun eliminar(id: UUID, ahora: Instant): Int
    protected abstract fun T.columnasSync(): ColumnasSync

    /** Filas de otras tablas que necesita la lectura. */
    protected open suspend fun preparar() = Unit

    @Test
    fun insertaYLeeTodosLosCampos() = runTest {
        preparar()
        dao.insertar(fila)

        assertTrue(fila in visibles().first())
        assertEquals(fila, obtenerConEliminadas(ID))
    }

    @Test
    fun insertarUnIdRepetidoFallaYConservaLaFila() = runTest {
        preparar()
        dao.insertar(fila)

        assertThrows(SQLiteConstraintException::class.java) { runBlocking { dao.insertar(modificada) } }
        assertEquals(fila, obtenerConEliminadas(ID))
    }

    @Test
    fun actualizaLaFila() = runTest {
        preparar()
        dao.insertar(fila)

        assertEquals(1, dao.actualizar(modificada))
        assertTrue(modificada in visibles().first())
        assertFalse(fila in visibles().first())
    }

    @Test
    fun actualizarUnaFilaInexistenteNoCambiaNada() = runTest {
        assertEquals(0, dao.actualizar(modificada))
    }

    @Test
    fun elBorradoLogicoOcultaLaFilaPeroLaConserva() = runTest {
        preparar()
        dao.insertar(fila)

        assertEquals(1, eliminar(ID, DESPUES))

        assertFalse(visibles().first().any { it == fila || it.columnasSync().eliminadoEn != null })
        assertEquals(
            ColumnasSync(creadoEn = CREACION, actualizadoEn = DESPUES, eliminadoEn = DESPUES, version = 2),
            obtenerConEliminadas(ID)?.columnasSync(),
        )
        assertEquals("Eliminar dos veces no debe cambiar la fila", 0, eliminar(ID, DESPUES))
    }

    companion object {
        val ID: UUID = id(1000)
    }
}
