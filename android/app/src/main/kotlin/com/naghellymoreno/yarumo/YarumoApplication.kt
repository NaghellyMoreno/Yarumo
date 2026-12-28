package com.naghellymoreno.yarumo

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class YarumoApplication : Application() {
    @Inject
    lateinit var controlBloqueo: ControlBloqueo

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(controlBloqueo)
        controlBloqueo.iniciar()
    }
}
