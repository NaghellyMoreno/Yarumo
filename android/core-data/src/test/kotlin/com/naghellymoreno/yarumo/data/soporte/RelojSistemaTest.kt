package com.naghellymoreno.yarumo.data.soporte

import java.time.temporal.ChronoUnit
import java.util.TimeZone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RelojSistemaTest {
    /** Entre estas dos zonas hay 26 horas: la fecha siempre es distinta. */
    @Test
    fun `la fecha de hoy sigue la zona horaria del dispositivo`() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Etc/GMT+12"))
            val oeste = RelojSistema(leerMarcaDeArranque = { 1 }).hoy()
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))
            val este = RelojSistema(leerMarcaDeArranque = { 1 }).hoy()
            assertEquals(true, ChronoUnit.DAYS.between(oeste, este) >= 1)
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
