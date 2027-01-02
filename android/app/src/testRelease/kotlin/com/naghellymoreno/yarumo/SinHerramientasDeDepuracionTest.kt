package com.naghellymoreno.yarumo

import com.naghellymoreno.yarumo.di.ModuloRol
import com.naghellymoreno.yarumo.domain.modelo.Rol
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Se corre con `:app:testReleaseUnitTest`. */
class SinHerramientasDeDepuracionTest {

    @Test
    fun `el rol siempre es administrador y nunca cambia`() = runTest {
        // toList solo termina porque el flujo no puede emitir nada más.
        assertEquals(listOf(Rol.ADMINISTRADOR), ModuloRol.fuenteRol().rol.toList())
    }

    @Test
    fun `no existen el selector de rol ni los datos de ejemplo`() {
        listOf("RolElegido", "DepuracionViewModel", "CargadorDatosEjemplo", "ArchivosEjemplo", "ArchivosEjemploDibujados").forEach {
            assertThrows(ClassNotFoundException::class.java, { Class.forName("$PAQUETE.$it") }, it)
        }
        // La versión vacía sí existe: comprueba que el paquete está bien escrito.
        assertTrue(Class.forName("$PAQUETE.HerramientasDepuracionKt").declaredMethods.isNotEmpty())
    }

    private companion object {
        const val PAQUETE = "com.naghellymoreno.yarumo.feature.depuracion"
    }
}
