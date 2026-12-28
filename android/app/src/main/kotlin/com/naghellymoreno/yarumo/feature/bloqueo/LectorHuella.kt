package com.naghellymoreno.yarumo.feature.bloqueo

import android.content.Context
import androidx.annotation.StringRes
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.naghellymoreno.yarumo.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

fun interface DisponibilidadHuella {
    /** Hay lector y al menos una huella registrada en el celular. */
    fun disponible(): Boolean
}

class LectorHuella @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : DisponibilidadHuella {
    override fun disponible(): Boolean =
        BiometricManager.from(contexto).canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
}

/** Muestra el diálogo del sistema. [onError] recibe un texto, o `null` si la persona canceló. */
internal fun FragmentActivity.pedirHuella(
    @StringRes titulo: Int,
    onExito: () -> Unit,
    onError: (texto: Int?) -> Unit,
) {
    val respuesta = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onExito()

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onError(
            when (errorCode) {
                BiometricPrompt.ERROR_CANCELED,
                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                BiometricPrompt.ERROR_USER_CANCELED,
                -> null
                BiometricPrompt.ERROR_LOCKOUT,
                BiometricPrompt.ERROR_LOCKOUT_PERMANENT,
                -> R.string.huella_error_intentos
                else -> R.string.huella_error
            },
        )
    }
    BiometricPrompt(this, ContextCompat.getMainExecutor(this), respuesta).authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(titulo))
            .setNegativeButtonText(getString(R.string.huella_cancelar))
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build(),
    )
}
