package com.naghellymoreno.yarumo.data.di

import com.naghellymoreno.yarumo.data.repositorio.RepositorioAccesosRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioAntecedentesRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioAuditoriaRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioDocumentosRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioEspecialidadesRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioFiliacionesRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioPendientesRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioPersonasRoom
import com.naghellymoreno.yarumo.data.repositorio.RepositorioRecordatoriosRoom
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAccesos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAntecedentes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioAuditoria
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioDocumentos
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioEspecialidades
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioFiliaciones
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPersonas
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface ModuloRepositorios {
    @Binds
    fun personas(implementacion: RepositorioPersonasRoom): RepositorioPersonas

    @Binds
    fun filiaciones(implementacion: RepositorioFiliacionesRoom): RepositorioFiliaciones

    @Binds
    fun accesos(implementacion: RepositorioAccesosRoom): RepositorioAccesos

    @Binds
    fun especialidades(implementacion: RepositorioEspecialidadesRoom): RepositorioEspecialidades

    @Binds
    fun documentos(implementacion: RepositorioDocumentosRoom): RepositorioDocumentos

    @Binds
    fun pendientes(implementacion: RepositorioPendientesRoom): RepositorioPendientes

    @Binds
    fun recordatorios(implementacion: RepositorioRecordatoriosRoom): RepositorioRecordatorios

    @Binds
    fun antecedentes(implementacion: RepositorioAntecedentesRoom): RepositorioAntecedentes

    @Binds
    fun auditoria(implementacion: RepositorioAuditoriaRoom): RepositorioAuditoria
}
