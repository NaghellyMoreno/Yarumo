package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.PersonaEntidad
import com.naghellymoreno.yarumo.data.soporte.DESPUES
import com.naghellymoreno.yarumo.data.soporte.GRUPO
import com.naghellymoreno.yarumo.data.soporte.OTRO_GRUPO
import com.naghellymoreno.yarumo.data.soporte.id
import com.naghellymoreno.yarumo.data.soporte.persona
import com.naghellymoreno.yarumo.domain.modelo.Sexo
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonaDaoTest : PruebaDeDao<PersonaEntidad>() {
    override val dao get() = base.personaDao()
    override val fila = persona(ID)
    override val modificada = fila.copy(
        nombres = "Beatriz",
        sexo = Sexo.NO_ESPECIFICADO,
        fallecido = true,
        notas = "Nota ficticia",
    )

    override fun visibles(): Flow<List<PersonaEntidad>> = dao.observarDelGrupo(GRUPO)
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun PersonaEntidad.columnasSync() = sync

    @Test
    fun listaSoloLasDelGrupoPorNombre() = runTest {
        dao.insertar(persona(id(10), nombres = "Carlos"))
        dao.insertar(persona(id(11), nombres = "Ana"))
        dao.insertar(persona(id(12), OTRO_GRUPO))

        assertEquals(listOf(id(11), id(10)), dao.observarDelGrupo(GRUPO).first().map { it.id })
    }

    @Test
    fun observarUnaPersonaDejaDeEmitirlaAlEliminarla() = runTest {
        dao.insertar(fila)
        assertEquals(fila, dao.observar(ID).first())

        dao.eliminar(ID, DESPUES)
        assertEquals(null, dao.observar(ID).first())
    }
}
