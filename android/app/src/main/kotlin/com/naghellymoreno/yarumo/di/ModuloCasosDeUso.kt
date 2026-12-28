package com.naghellymoreno.yarumo.di

import com.naghellymoreno.yarumo.domain.casosdeuso.ActivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.CambiarTiempoBloqueo
import com.naghellymoreno.yarumo.domain.casosdeuso.ConfigurarPin
import com.naghellymoreno.yarumo.domain.casosdeuso.ConsultarEspera
import com.naghellymoreno.yarumo.domain.casosdeuso.DesactivarHuella
import com.naghellymoreno.yarumo.domain.casosdeuso.PermitirCapturas
import com.naghellymoreno.yarumo.domain.casosdeuso.VerificarPin
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.HashPin
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaBloqueo
import com.naghellymoreno.yarumo.domain.seguridad.PoliticaIntentos
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.DisponibilidadHuella
import com.naghellymoreno.yarumo.feature.bloqueo.LectorHuella
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** El dominio no conoce Hilt, así que sus clases se construyen aquí. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloCasosDeUso {
    @Provides
    @Singleton
    fun controlBloqueo(almacen: AlmacenSeguridad, reloj: Reloj) = ControlBloqueo(
        almacen = almacen,
        politica = PoliticaBloqueo(reloj),
        reloj = reloj,
        alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    )

    @Provides
    fun disponibilidadHuella(lector: LectorHuella): DisponibilidadHuella = lector

    @Provides
    fun politicaIntentos(reloj: Reloj) = PoliticaIntentos(reloj)

    @Provides
    fun configurarPin(almacen: AlmacenSeguridad, hashPin: HashPin) = ConfigurarPin(almacen, hashPin)

    @Provides
    fun verificarPin(almacen: AlmacenSeguridad, hashPin: HashPin, politica: PoliticaIntentos) =
        VerificarPin(almacen, hashPin, politica)

    @Provides
    fun cambiarPin(almacen: AlmacenSeguridad, hashPin: HashPin, verificarPin: VerificarPin) =
        CambiarPin(almacen, hashPin, verificarPin)

    @Provides
    fun consultarEspera(almacen: AlmacenSeguridad, politica: PoliticaIntentos) = ConsultarEspera(almacen, politica)

    @Provides
    fun activarHuella(almacen: AlmacenSeguridad) = ActivarHuella(almacen)

    @Provides
    fun desactivarHuella(almacen: AlmacenSeguridad) = DesactivarHuella(almacen)

    @Provides
    fun cambiarTiempoBloqueo(almacen: AlmacenSeguridad) = CambiarTiempoBloqueo(almacen)

    @Provides
    fun permitirCapturas(almacen: AlmacenSeguridad) = PermitirCapturas(almacen)
}
