package com.naghellymoreno.yarumo

import android.os.Bundle
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.naghellymoreno.yarumo.feature.bloqueo.CapaBloqueo
import com.naghellymoreno.yarumo.feature.bloqueo.ControlBloqueo
import com.naghellymoreno.yarumo.navigation.YarumoApp
import com.naghellymoreno.yarumo.ui.theme.YarumoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Es FragmentActivity porque BiometricPrompt lo exige. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject
    lateinit var controlBloqueo: ControlBloqueo

    override fun onCreate(savedInstanceState: Bundle?) {
        // Protegida desde el inicio: se quita solo si el ajuste lo permite y la app está abierta.
        window.addFlags(FLAG_SECURE)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            controlBloqueo.capturasPermitidas.collect { permitidas ->
                if (permitidas) window.clearFlags(FLAG_SECURE) else window.addFlags(FLAG_SECURE)
            }
        }
        setContent {
            YarumoTheme {
                CapaBloqueo(controlBloqueo) {
                    YarumoApp()
                }
            }
        }
    }
}
