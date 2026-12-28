package com.naghellymoreno.yarumo.data.seguridad

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.naghellymoreno.yarumo.data.cifrado.Cifrador
import com.naghellymoreno.yarumo.domain.seguridad.AlmacenSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.Espera
import com.naghellymoreno.yarumo.domain.seguridad.EstadoSeguridad
import com.naghellymoreno.yarumo.domain.seguridad.PinProtegido
import com.naghellymoreno.yarumo.domain.seguridad.TiempoBloqueo
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Configuración del bloqueo en DataStore. El hash del PIN se guarda además cifrado con el Keystore:
 * un PIN tiene tan pocas combinaciones que, con el archivo copiado, PBKDF2 solo no bastaría.
 *
 * Si el archivo está dañado o el hash no se puede descifrar, falla y no ofrece un estado vacío.
 */
internal class AlmacenSeguridadDataStore(
    private val datos: DataStore<Preferences>,
    private val cifrador: Cifrador,
) : AlmacenSeguridad {

    override val estado: Flow<EstadoSeguridad> = datos.data.map(::leer).flowOn(Dispatchers.IO)

    override suspend fun actualizar(cambio: (EstadoSeguridad) -> EstadoSeguridad): EstadoSeguridad {
        lateinit var nuevo: EstadoSeguridad
        datos.edit { preferencias ->
            val actual = leer(preferencias)
            nuevo = cambio(actual)
            if (nuevo.pin !== actual.pin) escribirPin(preferencias, nuevo.pin)
            escribirEspera(preferencias, nuevo.espera)
            preferencias[HUELLA] = nuevo.huellaActiva
            preferencias[TIEMPO_BLOQUEO] = nuevo.tiempoBloqueo.name
            preferencias[CAPTURAS] = nuevo.permitirCapturas
            preferencias[INTENTOS] = nuevo.intentosFallidos
        }
        return nuevo
    }

    private fun leer(preferencias: Preferences): EstadoSeguridad {
        val inicial = EstadoSeguridad()
        return EstadoSeguridad(
            pin = leerPin(preferencias),
            huellaActiva = preferencias[HUELLA] ?: inicial.huellaActiva,
            tiempoBloqueo = preferencias[TIEMPO_BLOQUEO]?.let(TiempoBloqueo::valueOf) ?: inicial.tiempoBloqueo,
            permitirCapturas = preferencias[CAPTURAS] ?: inicial.permitirCapturas,
            intentosFallidos = preferencias[INTENTOS] ?: inicial.intentosFallidos,
            espera = leerEspera(preferencias),
        )
    }

    private fun leerPin(preferencias: Preferences): PinProtegido? {
        val hash = preferencias[HASH] ?: return null
        return PinProtegido(
            hash = cifrador.descifrar(hash),
            sal = checkNotNull(preferencias[SAL]) { "Falta la sal del PIN" },
            iteraciones = checkNotNull(preferencias[ITERACIONES]) { "Faltan las iteraciones del PIN" },
        )
    }

    private fun escribirPin(preferencias: MutablePreferences, pin: PinProtegido?) {
        // Ningún caso de uso borra el PIN: sin él, la app quedaría abierta para crear otro.
        checkNotNull(pin) { "El PIN no se puede borrar" }
        preferencias[HASH] = cifrador.cifrar(pin.hash)
        preferencias[SAL] = pin.sal
        preferencias[ITERACIONES] = pin.iteraciones
    }

    private fun leerEspera(preferencias: Preferences): Espera? {
        val duracion = preferencias[ESPERA_DURACION] ?: return null
        return Espera(
            duracion = duracion.milliseconds,
            fin = checkNotNull(preferencias[ESPERA_FIN]).milliseconds,
            marcaDeArranque = checkNotNull(preferencias[ESPERA_ARRANQUE]),
        )
    }

    private fun escribirEspera(preferencias: MutablePreferences, espera: Espera?) {
        if (espera == null) {
            listOf(ESPERA_DURACION, ESPERA_FIN, ESPERA_ARRANQUE).forEach { preferencias.remove(it) }
        } else {
            preferencias[ESPERA_DURACION] = espera.duracion.inWholeMilliseconds
            preferencias[ESPERA_FIN] = espera.fin.inWholeMilliseconds
            preferencias[ESPERA_ARRANQUE] = espera.marcaDeArranque
        }
    }

    private companion object {
        val HASH = byteArrayPreferencesKey("pin_hash_cifrado")
        val SAL = byteArrayPreferencesKey("pin_sal")
        val ITERACIONES = intPreferencesKey("pin_iteraciones")
        val HUELLA = booleanPreferencesKey("huella_activa")
        val TIEMPO_BLOQUEO = stringPreferencesKey("tiempo_bloqueo")
        val CAPTURAS = booleanPreferencesKey("permitir_capturas")
        val INTENTOS = intPreferencesKey("intentos_fallidos")
        val ESPERA_DURACION = longPreferencesKey("espera_duracion_ms")
        val ESPERA_FIN = longPreferencesKey("espera_fin_ms")
        val ESPERA_ARRANQUE = longPreferencesKey("espera_arranque")
    }
}
