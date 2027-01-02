package com.naghellymoreno.yarumo.di

import com.naghellymoreno.yarumo.domain.modelo.Rol
import com.naghellymoreno.yarumo.domain.sesion.FuenteRol
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.flowOf

/** En release siempre es administrador, hasta que el rol venga del inicio de sesión (T-32). */
@Module
@InstallIn(SingletonComponent::class)
object ModuloRol {
    @Provides
    fun fuenteRol(): FuenteRol = object : FuenteRol {
        override val rol = flowOf(Rol.ADMINISTRADOR)
    }
}
