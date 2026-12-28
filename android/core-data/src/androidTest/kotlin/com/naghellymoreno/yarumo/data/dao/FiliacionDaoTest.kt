package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.FiliacionEntidad
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.OTRO_GRUPO
import com.naghellymoreno.yarumo.data.soporte.filiacion
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.data.soporte.persona
import com.naghellymoreno.yarumo.domain.modelo.TipoFiliacion
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FiliacionDaoTest : PruebaDeDao<FiliacionEntidad>() {
    override val dao get() = base.filiacionDao()
    override val fila = filiacion(ID, id(10), id(11))
    override val modificada = fila.copy(tipo = TipoFiliacion.ADOPTIVA)

    override fun visibles(): Flow<List<FiliacionEntidad>> = dao.observarDelGrupo(GRUPO)
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun FiliacionEntidad.columnasSync() = sync

    override suspend fun preparar() {
        base.personaDao().insertar(persona(id(10)))
        base.personaDao().insertar(persona(id(11)))
    }

    @Test
    fun listaSoloLasDelGrupo() = runTest {
        preparar()
        base.personaDao().insertar(persona(id(20), OTRO_GRUPO))
        base.personaDao().insertar(persona(id(21), OTRO_GRUPO))
        dao.insertar(fila)
        dao.insertar(filiacion(id(1001), id(20), id(21)))

        assertEquals(listOf(fila), dao.observarDelGrupo(GRUPO).first())
    }

    @Test
    fun omiteLasDePersonasEliminadas() = runTest {
        preparar()
        dao.insertar(fila)

        base.personaDao().eliminar(id(11), DESPUES)
        assertEquals(emptyList<Any>(), dao.observarDelGrupo(GRUPO).first())
    }
}
