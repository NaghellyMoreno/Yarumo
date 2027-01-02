package com.naghellymoreno.yarumo

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.naghellymoreno.yarumo.feature.bloqueo.CapaBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.siSePuede
import com.naghellymoreno.yarumo.feature.documentos.AgregarViewModel
import com.naghellymoreno.yarumo.feature.documentos.archivoRecibido
import com.naghellymoreno.yarumo.feature.recordatorios.AbrirPendienteViewModel
import com.naghellymoreno.yarumo.feature.recordatorios.AtenderRecordatorios
import com.naghellymoreno.yarumo.feature.recordatorios.pendientePorAbrir
import com.naghellymoreno.yarumo.navigation.YarumoApp
import com.naghellymoreno.yarumo.ui.theme.YarumoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Es FragmentActivity porque BiometricPrompt lo exige. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject
    lateinit var controlBloqueo: ControlBloqueo

    @Inject
    lateinit var atenderRecordatorios: AtenderRecordatorios

    private val agregar: AgregarViewModel by viewModels()
    private val abrirPendiente: AbrirPendienteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Protegida desde el inicio: se quita solo si el ajuste lo permite y la app está abierta.
        window.addFlags(FLAG_SECURE)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        (application as YarumoApplication).prepararBloqueo()
        // Al recrear la pantalla el intent es el mismo de antes, y ya se atendió.
        if (savedInstanceState == null) recibir(intent)
        lifecycleScope.launch {
            controlBloqueo.capturasPermitidas.collect { permitidas ->
                if (permitidas) window.clearFlags(FLAG_SECURE) else window.addFlags(FLAG_SECURE)
            }
        }
        if (savedInstanceState == null) {
            // Por si el fabricante del celular detuvo las alarmas. Un fallo aquí no debe impedir abrir la app.
            lifecycleScope.launch(Dispatchers.Default) { siSePuede { atenderRecordatorios() } }
        }
        setContent {
            YarumoTheme {
                CapaBloqueo(controlBloqueo) {
                    YarumoApp()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recibir(intent)
    }

    private fun recibir(intent: Intent) {
        intent.archivoRecibido(packageName)?.let(agregar::recibir)
        intent.pendientePorAbrir()?.let(abrirPendiente::recibir)
    }
}
