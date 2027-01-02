package com.naghellymoreno.yarumo

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.allowRgb565
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import com.naghellymoreno.yarumo.feature.recordatorios.CelularDesbloqueado
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class YarumoApplication : Application(), SingletonImageLoader.Factory {
    @Inject
    lateinit var controlBloqueo: Lazy<ControlBloqueo>

    @Inject
    lateinit var celularDesbloqueado: CelularDesbloqueado

    private var bloqueoPreparado = false

    override fun onCreate() {
        super.onCreate()
        // Un recordatorio puede crear el proceso antes del primer desbloqueo del celular. Si se leyera entonces
        // la configuración de seguridad, fallaría y la app quedaría bloqueada hasta cerrarla.
        if (celularDesbloqueado()) prepararBloqueo()
    }

    /** [MainActivity] la llama siempre: solo se puede abrir con el celular ya desbloqueado. */
    fun prepararBloqueo() {
        if (bloqueoPreparado) return
        bloqueoPreparado = true
        ProcessLifecycleOwner.get().lifecycle.addObserver(controlBloqueo.get())
        controlBloqueo.get().iniciar()
    }

    /**
     * Pocas imágenes en memoria, para celulares de 2 GB (RNF-02), y sin caché en disco: las miniaturas
     * ya están en la caché de la app y las fotos originales no deben quedar copiadas en otro lugar.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.1).build() }
        .diskCache(null)
        // Las fotos no tienen transparencia: así ocupan la mitad.
        .allowRgb565(true)
        .build()
}
