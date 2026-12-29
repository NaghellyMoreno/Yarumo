package com.naghellymoreno.yarumo.data.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.naghellymoreno.yarumo.data.sesion.AlmacenSesionDataStore
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ModuloSesion {
    /** Va en `noBackupFilesDir`, junto a la base: sus ids no sirven sin ella. */
    @Provides
    @Singleton
    fun almacenSesion(@ApplicationContext contexto: Context): AlmacenSesion = AlmacenSesionDataStore(
        PreferenceDataStoreFactory.create { File(contexto.noBackupFilesDir, "sesion.preferences_pb") },
    )
}
