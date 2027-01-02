package com.naghellymoreno.yarumo.feature.depuracion

import com.naghellymoreno.yarumo.domain.falsos.AlmacenArchivosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAntecedentesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioDocumentosEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPendientesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.feature.personas.EntornoFamilia
import com.naghellymoreno.yarumo.feature.personas.probarFamilia
import kotlinx.coroutines.flow.first
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CargadorDatosEjemploTest {

    private class Entorno(val familia: EntornoFamilia) {
        val documentos = RepositorioDocumentosEnMemoria()
        val pendientes = RepositorioPendientesEnMemoria()
        val antecedentes = RepositorioAntecedentesEnMemoria(familia.personas)
        val cargador = CargadorDatosEjemplo(
            familia.almacen,
            familia.personas,
            familia.filiaciones,
            RepositorioEspecialidadesEnMemoria(),
            documentos,
            pendientes,
            antecedentes,
            AlmacenArchivosEnMemoria(),
            object : ArchivosEjemplo {
                override suspend fun <T> conArchivo(
                    titulo: String,
                    foto: Boolean,
                    paginas: Int,
                    usar: suspend (String) -> T,
                ): T = usar("file://ficticio/$titulo")
            },
            familia.reloj,
            EntornoRecordatorios(pendientes, familia.reloj).actualizar,
        )

        suspend fun personas() = familia.personas.observarDelGrupo(GRUPO.id).first()
    }

    @Test
    fun `crea un paciente FICTICIO con parientes FICTICIO y lo deja elegido`() = probarFamilia {
        with(Entorno(this)) {
            assertTrue(cargador.cargar())
            val creadas = personas()
            assertEquals(3, creadas.size)
            assertTrue(creadas.all { "FICTICIO" in it.nombres })
            assertEquals(creadas.single { it.esPaciente }.id, almacen.sesion.value?.ultimoPacienteId)
            assertEquals(2, filiaciones.observarDelGrupo(GRUPO.id).first().size)
        }
    }

    @Test
    fun `incluye privados, vencidos y realizados`() = probarFamilia {
        with(Entorno(this)) {
            cargador.cargar()
            assertTrue(documentos.todos.any { it.metadatos.privado } && documentos.todos.any { !it.metadatos.privado })
            assertTrue(antecedentes.todos.any { it.privado } && antecedentes.todos.any { !it.privado })
            assertTrue(pendientes.todos.any { it.estado == EstadoPendiente.REALIZADO })
            val ahora = reloj.ahora()
            assertTrue(
                pendientes.todos.any { it.estado == EstadoPendiente.PENDIENTE && it.fechaHora?.isBefore(ahora) == true },
            )
        }
    }

    @Test
    fun `repetir la carga no duplica nada y vuelve a elegir al paciente`() = probarFamilia {
        with(Entorno(this)) {
            cargador.cargar()
            suspend fun todo() = listOf(personas(), documentos.todos, pendientes.todos, antecedentes.todos)
            val antes = todo()
            almacen.actualizar { checkNotNull(it).copy(ultimoPacienteId = null) }

            assertFalse(cargador.cargar())
            assertEquals(antes, todo())
            assertTrue(almacen.sesion.value?.ultimoPacienteId != null)
        }
    }

    @Test
    fun `no cambia a las personas que ya existen y funciona con cualquier rol`() = probarFamilia {
        with(Entorno(this)) {
            val existente = personaFicticia(1, esPaciente = true)
            familia.personas.guardar(existente)
            almacen.actualizar { checkNotNull(it).copy(rol = Rol.LECTOR) }

            cargador.cargar()
            assertEquals(existente, personas().single { it.id == existente.id })
            assertTrue(documentos.todos.none { it.pacienteId == existente.id })
        }
    }

    @Test
    fun `los 50 documentos de la galería dicen FICTICIO y cubren los filtros`() = probarFamilia {
        with(Entorno(this)) {
            assertTrue(cargador.cargarGaleria())
            val nuevos = documentos.todos.filter { it.textoExtraido != null }
            assertEquals(50, nuevos.size)
            assertTrue(nuevos.all { "FICTICIO" in it.metadatos.titulo && "FICTICIO" in it.textoExtraido.orEmpty() })
            assertEquals(nuevos.size, nuevos.map { it.metadatos.titulo }.distinct().size)
            assertEquals(11, nuevos.map { it.metadatos.tipoId }.distinct().size)
            assertEquals(9, nuevos.map { it.metadatos.especialidadId }.distinct().size)
            assertTrue(nuevos.any { it.metadatos.privado } && nuevos.any { it.metadatos.fechaDocumento == null })
            assertTrue(nuevos.mapNotNull { it.metadatos.parteCuerpo }.containsAll(listOf("Tórax", "torax")))

            val antes = documentos.todos
            assertFalse(cargador.cargarGaleria())
            assertEquals(antes, documentos.todos)
        }
    }
}
