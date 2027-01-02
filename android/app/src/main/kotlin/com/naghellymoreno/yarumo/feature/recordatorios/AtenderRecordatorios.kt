package com.naghellymoreno.yarumo.feature.recordatorios

import android.content.Context
import android.os.UserManager
import com.naghellymoreno.yarumo.domain.casosdeuso.ActualizarRecordatorios
import com.naghellymoreno.yarumo.domain.soporte.Reloj
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Provider

/** Si ya se desbloqueó el celular desde que encendió. Antes de eso no se pueden leer la base ni las preferencias. */
fun interface CelularDesbloqueado {
    operator fun invoke(): Boolean
}

class CelularDesbloqueadoAndroid @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : CelularDesbloqueado {
    override fun invoke(): Boolean = contexto.getSystemService(UserManager::class.java).isUserUnlocked
}

/** Lo que se hace al sonar la alarma, al encender el celular, al cambiar la hora y al abrir la app. */
class AtenderRecordatorios @Inject constructor(
    private val desbloqueado: CelularDesbloqueado,
    private val proximoAviso: ProximoAviso,
    private val alarma: AlarmaSinDesbloquear,
    private val avisoGenerico: AvisoGenerico,
    private val reloj: Reloj,
    // Provider: crearlo abre la base, que no está disponible antes del primer desbloqueo.
    private val actualizar: Provider<ActualizarRecordatorios>,
) {
    suspend operator fun invoke() {
        if (desbloqueado()) {
            actualizar.get()()
            avisoGenerico.retirarGenerico()
        } else {
            atenderSinDesbloquear()
        }
    }

    /** Solo se sabe la hora del próximo. Al desbloquear, la base dice cuál era y cuáles siguen. */
    private fun atenderSinDesbloquear() {
        val hora = proximoAviso.leer() ?: return
        if (hora > reloj.ahora()) {
            alarma.programarInexacta(hora)
        } else {
            avisoGenerico.mostrarGenerico()
            proximoAviso.guardar(null)
        }
    }
}
