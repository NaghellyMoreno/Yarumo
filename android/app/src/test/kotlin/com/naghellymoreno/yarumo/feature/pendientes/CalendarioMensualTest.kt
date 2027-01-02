package com.naghellymoreno.yarumo.feature.pendientes

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CalendarioMensualTest {
    @Test
    fun `cada día queda en su columna`() {
        (1..12).map { YearMonth.of(2028, it) }.forEach { mes ->
            listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY).forEach { primero ->
                val semanas = semanasDe(mes, primero)
                assertTrue(semanas.all { it.size == 7 })
                assertEquals((1..mes.lengthOfMonth()).map(mes::atDay), semanas.flatten().filterNotNull())
                semanas.forEach { semana ->
                    semana.forEachIndexed { columna, dia ->
                        if (dia != null) assertEquals(primero.plus(columna.toLong()), dia.dayOfWeek)
                    }
                }
            }
        }
    }

    @Test
    fun `no agrega semanas vacías`() {
        // Febrero de 2026 empieza en domingo y tiene 28 días.
        val semanas = semanasDe(YearMonth.of(2026, 2), DayOfWeek.SUNDAY)
        assertEquals(4, semanas.size)
        assertEquals(LocalDate.of(2026, 2, 1), semanas.first().first())
    }
}
