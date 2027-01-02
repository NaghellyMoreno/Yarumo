package com.naghellymoreno.yarumo.data.di

import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.flowOf

/** En la app la da :app, que este módulo no conoce. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloRolDePrueba {
    @Provides
    fun fuenteRol(): FuenteRol = object : FuenteRol {
        override val rol = flowOf(Rol.ADMINISTRADOR)
    }
}
