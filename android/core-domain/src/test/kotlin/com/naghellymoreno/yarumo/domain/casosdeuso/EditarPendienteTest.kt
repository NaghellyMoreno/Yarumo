package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.RelojFalso
import com.naghellymoreno.yarumo.domain.falsos.RepositorioEspecialidadesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.assertFallo
import com.naghellymoreno.yarumo.domain.falsos.documentoFicticio
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.falsos.valorExitoso
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.EstadoPendiente
import com.naghellymoreno.yarumo.domain.modelo.TipoPendiente
import com.naghellymoreno.yarumo.domain.resultado.Campo
import com.naghellymoreno.yarumo.domain.resultado.Entidad
import com.naghellymoreno.yarumo.domain.resultado.ErrorDominio
import java.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EditarPendienteTest {
    private val reloj = RelojFalso()
    private val recordatorios = EntornoRecordatorios(reloj = reloj)
    private val pendientes = recordatorios.pendientes
    private val editar =
        EditarPendiente(pendientes, RepositorioEspecialidadesEnMemoria(), recordatorios.actualizar, reloj)
    private val fecha = reloj.ahora().plus(Duration.ofDays(3))
    private val original = pendienteFicticio(1, personaFicticia(1).id, fecha)
        .copy(documentoOrigenId = documentoFicticio(9, personaFicticia(1).id).id)
    private val datos = with(original) {
        EditarPendiente.Datos(especialidadId, tipo, titulo, fechaHora, todoElDia, lugar, notas, estado)
    }

    @Test
    fun `cambia los datos y conserva el paciente y el documento de origen`() = runTest {
        pendientes.guardar(original)
        val editado = editar(
            COLABORADOR,
            original.id,
            EditarPendiente.Datos(
                NEUROLOGIA, TipoPendiente.EXAMEN, " Otro ", null, true, " Clínica ", " ", EstadoPendiente.CANCELADO,
            ),
        ).valorExitoso()
        assertEquals(
            original.copy(
                especialidadId = NEUROLOGIA, tipo = TipoPendiente.EXAMEN, titulo = "Otro", fechaHora = null,
                todoElDia = false, lugar = "Clínica", notas = null, estado = EstadoPendiente.CANCELADO,
            ),
            editado,
        )
        assertEquals(listOf(editado), pendientes.todos)
    }

    @Test
    fun `un lector no puede editar`() = runTest {
        pendientes.guardar(original)
        assertFallo(ErrorDominio.SinPermiso, editar(LECTOR, original.id, datos.copy(titulo = "Otro")))
        assertEquals(listOf(original), pendientes.todos)
    }

    @Test
    fun `exige titulo, especialidad y que exista`() = runTest {
        assertFallo(ErrorDominio.NoEncontrado(Entidad.PENDIENTE), editar(COLABORADOR, original.id, datos))
        pendientes.guardar(original)
        assertFallo(
            ErrorDominio.CampoObligatorio(Campo.TITULO),
            editar(COLABORADOR, original.id, datos.copy(titulo = " ")),
        )
        assertFallo(
            ErrorDominio.NoEncontrado(Entidad.ESPECIALIDAD),
            editar(COLABORADOR, original.id, datos.copy(especialidadId = EspecialidadId(uuidFicticio(99)))),
        )
    }

    @Test
    fun `al cambiar la fecha reprograma y retira el aviso anterior`() = runTest {
        pendientes.guardar(original)
        recordatorios.cambiar(LECTOR, original.id, setOf(Antelacion.UN_DIA_ANTES)).valorExitoso()
        val nueva = fecha.plus(Duration.ofDays(7))
        editar(COLABORADOR, original.id, datos.copy(fechaHora = nueva)).valorExitoso()
        assertEquals(nueva.minus(Duration.ofDays(1)), recordatorios.alarma.hora)
        assertEquals(listOf(original.id), recordatorios.avisos.retirados)

        editar(COLABORADOR, original.id, datos.copy(fechaHora = null)).valorExitoso()
        assertNull(recordatorios.alarma.hora)
    }

    @Test
    fun `acercar la fecha no muestra de golpe los avisos que ya pasaron`() = runTest {
        pendientes.guardar(original)
        recordatorios.cambiar(LECTOR, original.id, setOf(Antelacion.UN_DIA_ANTES)).valorExitoso()
        reloj.avanzar(1.days)
        val enUnaHora = reloj.ahora().plus(Duration.ofHours(1))
        editar(COLABORADOR, original.id, datos.copy(fechaHora = enUnaHora)).valorExitoso()
        assertTrue(recordatorios.avisos.mostrados.isEmpty())
        assertEquals(enUnaHora, recordatorios.alarma.hora)
    }

    @Test
    fun `corregir el titulo no calla un aviso que viene retrasado`() = runTest {
        pendientes.guardar(original)
        recordatorios.cambiar(LECTOR, original.id, setOf(Antelacion.UN_DIA_ANTES)).valorExitoso()
        reloj.avanzar(2.days + 10.minutes)
        editar(COLABORADOR, original.id, datos.copy(titulo = "Corregido")).valorExitoso()
        recordatorios.actualizar()
        assertEquals(1, recordatorios.avisos.mostrados.size)
    }
}
