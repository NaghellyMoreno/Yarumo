package com.naghellymoreno.yarumo.feature.recordatorios

import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.domain.falsos.EntornoRecordatorios
import com.naghellymoreno.yarumo.domain.falsos.LECTOR
import com.naghellymoreno.yarumo.domain.falsos.pendienteFicticio
import com.naghellymoreno.yarumo.domain.falsos.personaFicticia
import com.naghellymoreno.yarumo.domain.modelo.Antelacion
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** El receptor real con los recordatorios en memoria. No toca las alarmas ni la base de la app. */
class ReceptorRecordatoriosTest {
    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val entorno = EntornoRecordatorios()
    private val cita = pendienteFicticio(20, personaFicticia(1).id, entorno.reloj.ahora().plus(Duration.ofDays(3)))

    /** Lo que avisa el receptor al recibir [accion]. Devuelve `false` si no hizo nada. */
    private fun recibir(accion: String): Boolean {
        val terminado = CountDownLatch(1)
        val receptor = ReceptorRecordatorios {
            entorno.actualizar()
            terminado.countDown()
        }
        receptor.onReceive(contexto, Intent(accion))
        return terminado.await(if (accion == DESCONOCIDA) 300 else 5_000, TimeUnit.MILLISECONDS)
    }

    @Test
    fun reprogramaAlReiniciarYAlCambiarLaHora() {
        runBlocking {
            entorno.pendientes.guardar(cita)
            entorno.cambiar(LECTOR, cita.id, setOf(Antelacion.DOS_HORAS_ANTES))
        }
        ReceptorRecordatorios.ACCIONES_DEL_SISTEMA.forEach { accion ->
            // Android borra las alarmas al apagarse.
            entorno.alarma.hora = null
            assertTrue(accion, recibir(accion))
            assertEquals(accion, checkNotNull(cita.fechaHora).minus(Duration.ofHours(2)), entorno.alarma.hora)
        }
    }

    @Test
    fun ignoraLoQueNoConoce() = assertFalse(recibir(DESCONOCIDA))

    @Test
    fun elManifiestoDeclaraLoMismoQueElReceptorAtiende() {
        val nombre = ComponentName(contexto, ReceptorRecordatorios::class.java)
        val banderas = PackageManager.MATCH_DIRECT_BOOT_AWARE or PackageManager.MATCH_DIRECT_BOOT_UNAWARE
        ReceptorRecordatorios.ACCIONES_DEL_SISTEMA.forEach { accion ->
            val intento = Intent(accion).setPackage(contexto.packageName)
            val receptores = contexto.packageManager.queryBroadcastReceivers(intento, banderas)
            assertTrue(accion, receptores.any { it.activityInfo.name == nombre.className })
        }
        val receptor = contexto.packageManager.getReceiverInfo(nombre, banderas)
        assertTrue(receptor.directBootAware)
        assertFalse(receptor.exported)
    }

    /** En el almacenamiento que se lee antes de desbloquear queda la hora y nada más. */
    @Test
    fun soloGuardaLaHoraDelProximoAviso() {
        val protegido = contexto.createDeviceProtectedStorageContext()
        val datos = protegido.getSharedPreferences(PRUEBA, Context.MODE_PRIVATE)
        val aparte = object : ContextWrapper(contexto) {
            override fun createDeviceProtectedStorageContext(): Context = object : ContextWrapper(protegido) {
                override fun getSharedPreferences(nombre: String, modo: Int): SharedPreferences = datos
            }
        }
        try {
            val hora = Instant.ofEpochMilli(1_800_000_000_000)
            ProximoAvisoAndroid(aparte).guardar(hora)
            assertEquals(mapOf<String, Any>("hora" to hora.toEpochMilli()), datos.all)
            assertEquals(hora, ProximoAvisoAndroid(aparte).leer())
            ProximoAvisoAndroid(aparte).guardar(null)
            assertNull(ProximoAvisoAndroid(aparte).leer())
        } finally {
            protegido.deleteSharedPreferences(PRUEBA)
        }
    }

    private companion object {
        const val DESCONOCIDA = "com.naghellymoreno.yarumo.OTRA"
        const val PRUEBA = "prueba_proximo_aviso"
    }
}
