package com.naghellymoreno.yarumo.data.di

import android.content.Context
import com.naghellymoreno.yarumo.data.archivos.AlmacenArchivosAndroid
import com.naghellymoreno.yarumo.domain.soporte.AlmacenArchivos
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ModuloArchivos {
    /** Una sola instancia: así trabaja en un archivo a la vez. */
    @Provides
    @Singleton
    fun almacenArchivos(@ApplicationContext contexto: Context): AlmacenArchivos =
        AlmacenArchivosAndroid(contexto.filesDir, contexto.cacheDir, contexto.contentResolver)
}
