package com.naghellymoreno.yarumo.data.soporte

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/** Hilt exige su propia Application para armar el grafo en las pruebas. */
class EjecutorPruebasHilt : AndroidJUnitRunner() {
    override fun newApplication(cargador: ClassLoader?, nombre: String?, contexto: Context?): Application =
        super.newApplication(cargador, HiltTestApplication::class.java.name, contexto)
}
