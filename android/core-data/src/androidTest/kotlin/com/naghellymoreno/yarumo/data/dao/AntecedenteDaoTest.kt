package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.AntecedenteEntidad
import com.naghellymoreno.yarumo.data.soporte.CARDIOLOGIA
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.NEUROLOGIA
import com.naghellymoreno.yarumo.data.soporte.OTRO_GRUPO
import com.naghellymoreno.yarumo.data.soporte.antecedente
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.data.soporte.persona
import com.naghellymoreno.yarumo.domain.modelo.FuenteAntecedente
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AntecedenteDaoTest : PruebaDeDao<AntecedenteEntidad>() {
    override val dao get() = base.antecedenteDao()
    override val fila = antecedente(ID, id(10))
    override val modificada = fila.copy(
        condicion = "Otra ficticia",
        fuente = FuenteAntecedente.DOCUMENTO,
        documentoId = id(5),
    )

    override fun visibles(): Flow<List<AntecedenteEntidad>> = dao.observarDePersona(id(10))
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun AntecedenteEntidad.columnasSync() = sync

    @Test
    fun filtraPorPersona() = runTest {
        dao.insertar(fila)
        dao.insertar(antecedente(id(1), id(11)))

        assertEquals(listOf(fila), dao.observarDePersona(id(10)).first())
    }

    @Test
    fun filtraPorGrupoYEspecialidadYOmiteEliminados() = runTest {
        base.personaDao().insertar(persona(id(10)))
        base.personaDao().insertar(persona(id(11)))
        base.personaDao().insertar(persona(id(12)))
        base.personaDao().insertar(persona(id(20), OTRO_GRUPO))
        dao.insertar(fila)
        dao.insertar(antecedente(id(1), id(10), NEUROLOGIA))
        dao.insertar(antecedente(id(2), id(20)))
        dao.insertar(antecedente(id(3), id(11)))
        dao.insertar(antecedente(id(4), id(12)))
        dao.eliminar(id(3), DESPUES)
        base.personaDao().eliminar(id(12), DESPUES)

        assertEquals(listOf(fila), dao.observarDelGrupoPorEspecialidad(GRUPO, CARDIOLOGIA).first())
    }
}
