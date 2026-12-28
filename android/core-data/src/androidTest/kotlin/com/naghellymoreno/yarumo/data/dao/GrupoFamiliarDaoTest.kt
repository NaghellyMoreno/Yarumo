package com.naghellymoreno.yarumo.data.dao

import com.naghellymoreno.yarumo.data.entidad.GrupoFamiliarEntidad
import com.naghellymoreno.yarumo.data.soporte.grupo
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GrupoFamiliarDaoTest : PruebaDeDao<GrupoFamiliarEntidad>() {
    override val dao get() = base.grupoFamiliarDao()
    override val fila = grupo(ID)
    override val modificada = fila.copy(nombre = "Otra familia ficticia")

    override fun visibles(): Flow<List<GrupoFamiliarEntidad>> = dao.observar(ID).map { listOfNotNull(it) }
    override suspend fun obtenerConEliminadas(id: UUID) = dao.obtenerConEliminadas(id)
    override suspend fun eliminar(id: UUID, ahora: Instant) = dao.eliminar(id, ahora)
    override fun GrupoFamiliarEntidad.columnasSync() = sync
}
