package com.naghellymoreno.yarumo.di

import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPreferencias
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarRecordatorios
import com.naghellymoreno.yarumo.domain.casosdeuso.RecordarPendientesRecibidos
import com.naghellymoreno.yarumo.domain.preferencias.AlmacenPreferencias
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioPendientes
import com.naghellymoreno.yarumo.domain.repositorio.RepositorioRecordatorios
import com.naghellymoreno.yarumo.domain.soporte.Alarma
import com.naghellymoreno.yarumo.domain.soporte.Avisos
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.recordatorios.AlarmaAndroid
import com.naghellymoreno.yarumo.feature.recordatorios.AlarmaSinDesbloquear
import com.naghellymoreno.yarumo.feature.recordatorios.AvisoGenerico
import com.naghellymoreno.yarumo.feature.recordatorios.CelularDesbloqueado
import com.naghellymoreno.yarumo.feature.recordatorios.CelularDesbloqueadoAndroid
import com.naghellymoreno.yarumo.feature.recordatorios.NotificadorAndroid
import com.naghellymoreno.yarumo.feature.recordatorios.PermisoAlarmasExactas
import com.naghellymoreno.yarumo.feature.recordatorios.PermisoAlarmasExactasAndroid
import com.naghellymoreno.yarumo.feature.recordatorios.ProximoAviso
import com.naghellymoreno.yarumo.feature.recordatorios.ProximoAvisoAndroid
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
interface ModuloRecordatorios {
    @Binds
    fun alarma(implementacion: AlarmaAndroid): Alarma

    @Binds
    fun alarmaSinDesbloquear(implementacion: AlarmaAndroid): AlarmaSinDesbloquear

    @Binds
    fun permisoAlarmas(implementacion: PermisoAlarmasExactasAndroid): PermisoAlarmasExactas

    @Binds
    fun proximoAviso(implementacion: ProximoAvisoAndroid): ProximoAviso

    @Binds
    fun avisos(implementacion: NotificadorAndroid): Avisos

    @Binds
    fun avisoGenerico(implementacion: NotificadorAndroid): AvisoGenerico

    @Binds
    fun celularDesbloqueado(implementacion: CelularDesbloqueadoAndroid): CelularDesbloqueado

    companion object {
        /** Una sola: su turno evita que la alarma y la pantalla muestren el mismo aviso. */
        @Provides
        @Singleton
        fun actualizarRecordatorios(
            recordatorios: RepositorioRecordatorios,
            alarma: Alarma,
            avisos: Avisos,
            reloj: Reloj,
        ) = ActualizarRecordatorios(recordatorios, alarma, avisos, reloj)

        @Provides
        fun cambiarRecordatorios(
            pendientes: RepositorioPendientes,
            recordatorios: RepositorioRecordatorios,
            actualizar: ActualizarRecordatorios,
            reloj: Reloj,
        ) = CambiarRecordatorios(pendientes, recordatorios, actualizar, reloj)

        @Provides
        fun cambiarPreferencias(almacen: AlmacenPreferencias, actualizar: ActualizarRecordatorios) =
            CambiarPreferencias(almacen, actualizar)

        @Provides
        fun recordarPendientesRecibidos(
            preferencias: AlmacenPreferencias,
            recordatorios: RepositorioRecordatorios,
            actualizar: ActualizarRecordatorios,
            reloj: Reloj,
        ) = RecordarPendientesRecibidos(preferencias, recordatorios, actualizar, reloj)
    }
}
