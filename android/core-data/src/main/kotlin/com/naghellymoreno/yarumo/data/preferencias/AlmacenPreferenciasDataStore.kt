package com.naghellymoreno.yarumo.data.preferencias

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.preferencias.Preferencias
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class AlmacenPreferenciasDataStore(private val datos: DataStore<Preferences>) : AlmacenPreferencias {
    override val preferencias: Flow<Preferencias> = datos.data.map(::leer).distinctUntilChanged()

    override suspend fun actualizar(cambio: (Preferencias) -> Preferencias): Preferencias {
        lateinit var nuevas: Preferencias
        datos.edit {
            nuevas = cambio(leer(it))
            it[AJENOS] = nuevas.recordarAjenos
            it[PUNTUALES] = nuevas.recordatoriosPuntuales
            it[OCULTAR_GUIA] = nuevas.ocultarGuiaFabricante
        }
        return nuevas
    }

    private fun leer(guardadas: Preferences): Preferencias {
        val iniciales = Preferencias()
        return Preferencias(
            recordarAjenos = guardadas[AJENOS] ?: iniciales.recordarAjenos,
            recordatoriosPuntuales = guardadas[PUNTUALES] ?: iniciales.recordatoriosPuntuales,
            ocultarGuiaFabricante = guardadas[OCULTAR_GUIA] ?: iniciales.ocultarGuiaFabricante,
        )
    }

    private companion object {
        val AJENOS = booleanPreferencesKey("recordar_ajenos")
        val PUNTUALES = booleanPreferencesKey("recordatorios_puntuales")
        val OCULTAR_GUIA = booleanPreferencesKey("ocultar_guia_fabricante")
    }
}
