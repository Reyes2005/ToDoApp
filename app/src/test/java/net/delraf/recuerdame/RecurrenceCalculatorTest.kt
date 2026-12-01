package net.delraf.recuerdame

import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.reminders.RecurrenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RecurrenceCalculatorTest {

    @Test
    fun tareaSinRepeticion_retornaNullAlCalcularSiguienteDisparo() {
        val base = 1_700_000_000_000L
        assertNull(
            RecurrenceCalculator.calculateNextTrigger(
                baseTriggerMillis = base,
                type = RecurrenceType.NONE,
                interval = 1,
                nowMillis = base
            )
        )
    }

    @Test
    fun repeticionEnMinutosYHoras_avanzaAlSiguienteInstanteFuturo() {
        val base = 1_700_000_000_000L
        val next15Min = RecurrenceCalculator.calculateNextTrigger(
            baseTriggerMillis = base,
            type = RecurrenceType.CUSTOM_MINUTES,
            interval = 15,
            nowMillis = base
        )
        assertEquals(base + 15 * 60_000L, next15Min)

        // Si ya pasaron 5 horas desde base con intervalo de 2 horas, debe saltar a +6 horas
        val nowAfter5Hours = base + 5 * 3_600_000L
        val next2Hours = RecurrenceCalculator.calculateNextTrigger(
            baseTriggerMillis = base,
            type = RecurrenceType.HOURLY,
            interval = 2,
            nowMillis = nowAfter5Hours
        )
        assertEquals(base + 6 * 3_600_000L, next2Hours)
    }

    @Test
    fun repeticionDiariaSemanalYMensual_calculaCorrectamente() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 15, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val base = cal.timeInMillis

        val nextDay = RecurrenceCalculator.calculateNextTrigger(base, RecurrenceType.DAILY, 1, base)
        assertEquals(base + 86_400_000L, nextDay)

        val nextWeek = RecurrenceCalculator.calculateNextTrigger(base, RecurrenceType.WEEKLY, 1, base)
        assertEquals(base + 7L * 86_400_000L, nextWeek)

        val nextMonth = RecurrenceCalculator.calculateNextTrigger(base, RecurrenceType.MONTHLY, 1, base)
        val expectedCal = Calendar.getInstance().apply {
            timeInMillis = nextMonth!!
        }
        assertEquals(Calendar.FEBRUARY, expectedCal.get(Calendar.MONTH))
        assertEquals(15, expectedCal.get(Calendar.DAY_OF_MONTH))
        assertTrue(nextMonth!! > base)
    }
}
