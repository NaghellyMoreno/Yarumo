package com.naghellymoreno.yarumo.di

import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
import com.naghellymoreno.yarumo.feature.depuracion.ArchivosEjemplo
import com.naghellymoreno.yarumo.feature.depuracion.ArchivosEjemploDibujados
import com.naghellymoreno.yarumo.feature.depuracion.RolElegido
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Solo en debug: el rol se elige en Ajustes y se pueden cargar datos de ejemplo. */
@Module
@InstallIn(SingletonComponent::class)
interface ModuloDepuracion {
    @Binds
    fun fuenteRol(implementacion: RolElegido): FuenteRol

    @Binds
    fun archivosEjemplo(implementacion: ArchivosEjemploDibujados): ArchivosEjemplo
}
