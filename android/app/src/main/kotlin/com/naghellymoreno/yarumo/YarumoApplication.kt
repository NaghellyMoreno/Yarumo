package com.naghellymoreno.yarumo

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.allowRgb565
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class YarumoApplication : Application(), SingletonImageLoader.Factory {
    @Inject
    lateinit var controlBloqueo: ControlBloqueo

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(controlBloqueo)
        controlBloqueo.iniciar()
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
