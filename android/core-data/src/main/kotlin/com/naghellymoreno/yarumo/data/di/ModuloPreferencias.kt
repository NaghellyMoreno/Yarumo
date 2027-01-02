package com.naghellymoreno.yarumo.data.di

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.naghellymoreno.yarumo.data.preferencias.AlmacenPreferenciasDataStore
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ModuloPreferencias {
    /** A diferencia del bloqueo, si el archivo se daña vuelve a lo inicial: no protege nada. */
    @Provides
    @Singleton
    fun almacenPreferencias(@ApplicationContext contexto: Context): AlmacenPreferencias = AlmacenPreferenciasDataStore(
        PreferenceDataStoreFactory.create(ReplaceFileCorruptionHandler { emptyPreferences() }) {
            File(contexto.noBackupFilesDir, "preferencias.preferences_pb")
        },
    )
}
