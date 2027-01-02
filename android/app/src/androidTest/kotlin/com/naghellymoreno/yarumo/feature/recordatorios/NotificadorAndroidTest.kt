package com.naghellymoreno.yarumo.feature.recordatorios

import android.app.Notification
import android.content.Context
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import com.naghellymoreno.yarumo.R
import com.naghellymoreno.yarumo.domain.falsos.uuidFicticio
import com.naghellymoreno.yarumo.domain.modelo.PendienteId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Revisa las notificaciones sin mostrarlas. */
class NotificadorAndroidTest {
    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val id = PendienteId(uuidFicticio(20))
    private val generico = contexto.getString(R.string.aviso_texto)

    private fun Notification.textos() = listOf(
        Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT, Notification.EXTRA_SUB_TEXT,
        Notification.EXTRA_INFO_TEXT, Notification.EXTRA_SUMMARY_TEXT,
    ).mapNotNull { extras.getCharSequence(it)?.toString() } + listOfNotNull(tickerText?.toString())

    @Test
    fun conLaPantallaBloqueadaSoloDiceElTextoGenerico() {
        val notificacion = NotificadorAndroid(contexto).crear(id, yaEsHora = true)
        assertEquals(Notification.VISIBILITY_PRIVATE, notificacion.visibility)
        val publica = checkNotNull(notificacion.publicVersion)
        assertEquals("Tienes un pendiente de salud", generico)
        assertEquals(listOf(generico), publica.textos())
        assertNull(publica.actions)
        // Desbloqueada tampoco da detalles: solo agrega los botones.
        assertEquals(listOf(generico), notificacion.textos())
    }

    @Test
    fun losBotonesSoloSalenALaHora() {
        val notificador = NotificadorAndroid(contexto)
        assertNull(notificador.crear(id, yaEsHora = false).actions)
        assertEquals(
            listOf(R.string.aviso_ya_lo_hice, R.string.pendiente_reprogramar).map(contexto::getString),
            notificador.crear(id, yaEsHora = true).actions.map { it.title.toString() },
        )
    }

    @Test
    fun cadaBotonAbreSuPendiente() {
        AccionPendiente.entries.forEach {
            assertEquals(PendientePorAbrir(id, it), abrirPendiente(contexto, id, it).pendientePorAbrir())
        }
        val ver = abrirPendiente(contexto, id, AccionPendiente.VER)
        // Para que Android no confunda sus PendingIntent.
        assertFalse(ver.filterEquals(abrirPendiente(contexto, id, AccionPendiente.REALIZAR)))
        assertFalse(ver.filterEquals(abrirPendiente(contexto, PendienteId(uuidFicticio(21)), AccionPendiente.VER)))
        assertTrue(ver.component?.packageName == contexto.packageName)
    }

    @Test
    fun noRepiteLaAccionAlVolverDesdeRecientes() {
        val intento = abrirPendiente(contexto, id, AccionPendiente.REALIZAR)
            .addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(intento.pendientePorAbrir())
        assertNull(Intent(Intent.ACTION_MAIN).pendientePorAbrir())
    }
}
