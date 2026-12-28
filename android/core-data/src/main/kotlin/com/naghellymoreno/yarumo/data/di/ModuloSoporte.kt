package com.naghellymoreno.yarumo.data.di

import com.naghellymoreno.yarumo.data.soporte.GeneradorIdV7
import com.naghellymoreno.yarumo.data.soporte.RelojSistema
import com.naghellymoreno.yarumo.domain.soporte.GeneradorId
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface ModuloSoporte {
    @Binds
    fun reloj(implementacion: RelojSistema): Reloj

    @Binds
    fun generadorId(implementacion: GeneradorIdV7): GeneradorId
}
