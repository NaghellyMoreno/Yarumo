package com.naghellymoreno.yarumo.domain.casosdeuso

import com.naghellymoreno.yarumo.domain.falsos.ADMINISTRADOR
import com.naghellymoreno.yarumo.domain.falsos.CARDIOLOGIA
import com.naghellymoreno.yarumo.domain.falsos.COLABORADOR
import com.naghellymoreno.yarumo.domain.falsos.GRUPO
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.NEUROLOGIA
import com.naghellymoreno.yarumo.domain.falsos.OTRO_GRUPO
import com.naghellymoreno.yarumo.domain.falsos.RepositorioAntecedentesEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.RepositorioPersonasEnMemoria
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.modelo.Antecedente
import com.naghellymoreno.yarumo.domain.modelo.AntecedenteId
import com.naghellymoreno.yarumo.domain.modelo.EspecialidadId
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ListarAntecedentesPorEspecialidadTest {
    private val personas = RepositorioPersonasEnMemoria()
    private val antecedentes = RepositorioAntecedentesEnMemoria(personas)
    private val listar = ListarAntecedentesPorEspecialidad(antecedentes)

    private fun antecedente(
        numero: Long,
        personaId: PersonaId,
        especialidadId: EspecialidadId = CARDIOLOGIA,
        privado: Boolean = false,
    ) = Antecedente(
        id = AntecedenteId(uuidFicticio(numero)),
        personaId = personaId,
        condicion = "Condición $numero",
        cie10 = null,
        edadDiagnostico = null,
        especialidadId = especialidadId,
        causaMuerte = false,
        fuente = FuenteAntecedente.RELATO_FAMILIAR,
        documentoId = null,
        privado = privado,
        notas = null,
    )

    @Test
    fun `incluye a todo el grupo y solo la especialidad pedida`() = runTest {
        val ana = personaFicticia(1)
        val beto = personaFicticia(2)
        val ajena = personaFicticia(3, grupoId = OTRO_GRUPO.id)
        listOf(ana, beto, ajena).forEach { personas.guardar(it) }
        val deAna = antecedente(1, ana.id)
        val deBeto = antecedente(2, beto.id)
        listOf(deAna, deBeto, antecedente(3, ana.id, NEUROLOGIA), antecedente(4, ajena.id))
            .forEach { antecedentes.guardar(it) }

        assertEquals(listOf(deAna, deBeto), listar(LECTOR, GRUPO.id, CARDIOLOGIA).first())
    }

    @Test
    fun `los privados solo los ve el administrador`() = runTest {
        val ana = personaFicticia(1)
        personas.guardar(ana)
        val publico = antecedente(1, ana.id)
        val privado = antecedente(2, ana.id, privado = true)
        listOf(publico, privado).forEach { antecedentes.guardar(it) }

        assertEquals(listOf(publico, privado), listar(ADMINISTRADOR, GRUPO.id, CARDIOLOGIA).first())
        assertEquals(listOf(publico), listar(COLABORADOR, GRUPO.id, CARDIOLOGIA).first())
        assertEquals(listOf(publico), listar(LECTOR, GRUPO.id, CARDIOLOGIA).first())
    }
}
