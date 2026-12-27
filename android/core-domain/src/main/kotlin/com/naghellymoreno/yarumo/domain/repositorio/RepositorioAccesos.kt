package com.naghellymoreno.yarumo.domain.repositorio

import com.naghellymoreno.yarumo.domain.modelo.Acceso
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import kotlinx.coroutines.flow.Flow

/** Las lecturas incluyen los accesos revocados; quien consulta debe revisar el estado. */
interface RepositorioAccesos {
    fun observarDelPaciente(pacienteId: PersonaId): Flow<List<Acceso>>

    fun observarDelUsuario(usuarioId: UsuarioId): Flow<List<Acceso>>

    suspend fun guardar(acceso: Acceso)
}
