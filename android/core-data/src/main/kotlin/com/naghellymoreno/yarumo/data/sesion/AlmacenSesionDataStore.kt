package com.naghellymoreno.yarumo.data.sesion

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.naghellymoreno.yarumo.domain.modelo.GrupoId
import com.naghellymoreno.yarumo.domain.modelo.PersonaId
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.modelo.UsuarioId
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
import com.naghellymoreno.yarumo.domain.sesion.SesionLocal
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/** Sesión en DataStore. Solo guarda identificadores, sin nombres ni datos médicos. */
internal class AlmacenSesionDataStore(
    private val datos: DataStore<Preferences>,
    private val fuenteRol: FuenteRol,
) : AlmacenSesion {

    override val sesion: Flow<SesionLocal?> = combine(datos.data, fuenteRol.rol, ::leer).distinctUntilChanged()

    override suspend fun actualizar(cambio: (SesionLocal?) -> SesionLocal): SesionLocal {
        lateinit var nueva: SesionLocal
        val rol = fuenteRol.rol.first()
        datos.edit { preferencias ->
            nueva = cambio(leer(preferencias, rol)).copy(rol = rol)
            preferencias[USUARIO] = nueva.usuarioId.valor.toString()
            preferencias[GRUPO] = nueva.grupoId.valor.toString()
            val paciente = nueva.ultimoPacienteId
            if (paciente == null) preferencias.remove(PACIENTE) else preferencias[PACIENTE] = paciente.valor.toString()
        }
        return nueva
    }

    private fun leer(preferencias: Preferences, rol: Rol): SesionLocal? {
        val usuario = preferencias[USUARIO] ?: return null
        return SesionLocal(
            usuarioId = UsuarioId(UUID.fromString(usuario)),
            grupoId = GrupoId(UUID.fromString(checkNotNull(preferencias[GRUPO]) { "Falta el grupo" })),
            ultimoPacienteId = preferencias[PACIENTE]?.let { PersonaId(UUID.fromString(it)) },
            rol = rol,
        )
    }

    private companion object {
        val USUARIO = stringPreferencesKey("usuario_id")
        val GRUPO = stringPreferencesKey("grupo_id")
        val PACIENTE = stringPreferencesKey("ultimo_paciente_id")
    }
}
