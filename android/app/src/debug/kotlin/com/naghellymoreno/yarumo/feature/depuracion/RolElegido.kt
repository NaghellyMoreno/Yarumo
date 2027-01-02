package com.naghellymoreno.yarumo.feature.depuracion

import android.content.Context
import androidx.core.content.edit
import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** Rol para probar la app como colaborador o lector. Se conserva al cerrarla. */
@Singleton
class RolElegido @Inject constructor(@ApplicationContext private val contexto: Context) : FuenteRol {
    /** `null` hasta leer el guardado. */
    private val elegido = MutableStateFlow<Rol?>(null)

    private val preferencias get() = contexto.getSharedPreferences("depuracion", Context.MODE_PRIVATE)

    override val rol: Flow<Rol> = flow {
        val guardado = preferencias.getString(CLAVE, null)
        elegido.compareAndSet(null, Rol.entries.find { it.name == guardado } ?: Rol.ADMINISTRADOR)
        emitAll(elegido.filterNotNull())
    }.flowOn(Dispatchers.IO)

    suspend fun elegir(rol: Rol) = withContext(Dispatchers.IO) {
        preferencias.edit { putString(CLAVE, rol.name) }
        elegido.value = rol
    }

    private companion object {
        const val CLAVE = "rol"
    }
}
