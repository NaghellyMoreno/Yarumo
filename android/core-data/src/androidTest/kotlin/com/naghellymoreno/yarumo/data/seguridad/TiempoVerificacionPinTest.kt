package com.naghellymoreno.yarumo.data.seguridad

import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.domain.resultado.Resultado
import com.naghellymoreno.yarumo.domain.seguridad.Pin
import com.naghellymoreno.yarumo.domain.seguridad.PinProtegido
import kotlin.time.measureTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mide en el celular la calibración y la verificación del PIN. El resultado sale en la consola. */
class TiempoVerificacionPinTest {

    @Test
    fun verificarElPinTardaCercaDe300Ms() = runBlocking {
        val hashPin = HashPinPbkdf2()
        val pin = (Pin.nuevo("2580") as Resultado.Exito).valor

        val guardado: PinProtegido
        val crear = measureTime { guardado = hashPin.proteger(pin) }
        val verificaciones = List(10) {
            measureTime { assertTrue(hashPin.verificar(pin, guardado)) }.inWholeMilliseconds
        }

        val informe = "iteraciones=${guardado.iteraciones} crear=${crear.inWholeMilliseconds} ms " +
            "verificar=$verificaciones ms mediana=${verificaciones.sorted()[5]} ms"
        InstrumentationRegistry.getInstrumentation().sendStatus(0, Bundle().apply { putString("tiempo_pin", informe) })

        // Margen amplio: solo avisa si la calibración deja de funcionar.
        assertTrue(informe, verificaciones.sorted()[5] in 100..1_000)
    }
}
