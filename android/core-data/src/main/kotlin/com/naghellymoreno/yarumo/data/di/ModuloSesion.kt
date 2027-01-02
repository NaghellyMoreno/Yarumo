package com.naghellymoreno.yarumo.data.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.naghellymoreno.yarumo.data.sesion.AlmacenSesionDataStore
import com.naghellymoreno.yarumo.domain.sesion.AlmacenSesion
import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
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
    /**
     * El archivo va en `noBackupFilesDir`, junto a la base: sus ids no sirven sin ella.
     * [FuenteRol] la da :app, distinta para cada tipo de compilación.
     */
    @Provides
    @Singleton
    fun almacenSesion(
        @ApplicationContext contexto: Context,
        fuenteRol: FuenteRol,
    ): AlmacenSesion = AlmacenSesionDataStore(
        PreferenceDataStoreFactory.create { File(contexto.noBackupFilesDir, "sesion.preferences_pb") },
        fuenteRol,
    )
}
