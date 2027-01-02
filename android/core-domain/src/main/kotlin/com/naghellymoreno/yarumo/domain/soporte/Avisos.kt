package com.naghellymoreno.yarumo.domain.soporte

import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import java.time.Instant

/** La única alarma de la app: la del próximo aviso. Funciona sin internet. */
interface Alarma {
    /** Reemplaza la anterior. Con `null` la cancela. */
    suspend fun programar(hora: Instant?)
}

/** Notificaciones del celular. Nunca llevan datos del pendiente, solo su id para poder abrirlo. */
interface Avisos {
    /** [yaEsHora] ofrece marcarlo como realizado o reprogramarlo. */
    fun mostrar(pendienteId: PendienteId, yaEsHora: Boolean)

    fun retirar(pendienteId: PendienteId)
}
