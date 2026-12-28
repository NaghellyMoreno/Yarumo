package com.naghellymoreno.yarumo.data.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.naghellymoreno.yarumo.data.cifrado.CifradorKeystore
import com.naghellymoreno.yarumo.data.seguridad.AlmacenSeguridadDataStore
import com.naghellymoreno.yarumo.data.seguridad.HashPinPbkdf2
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface ModuloSeguridad {
    @Binds
    fun hashPin(implementacion: HashPinPbkdf2): HashPin

    companion object {
        /**
         * Va en `noBackupFilesDir`, como la base. No se define qué hacer si el archivo se daña:
         * DataStore falla y la app sigue bloqueada.
         */
        @Provides
        @Singleton
        fun almacenSeguridad(@ApplicationContext contexto: Context): AlmacenSeguridad = AlmacenSeguridadDataStore(
            datos = PreferenceDataStoreFactory.create {
                File(contexto.noBackupFilesDir, "seguridad.preferences_pb")
            },
            cifrador = CifradorKeystore("yarumo_pin"),
        )
    }
}
