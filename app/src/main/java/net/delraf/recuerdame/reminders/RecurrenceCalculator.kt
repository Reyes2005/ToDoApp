package net.delraf.recuerdame.reminders

import net.delraf.recuerdame.data.local.RecurrenceType
import java.util.Calendar

/**
 * Calculadora pura de fechas/horas para reprogramar recordatorios periódicos sin dependencias Android.
 */
object RecurrenceCalculator {

    private const val MINUTE_MILLIS = 60_000L
    private const val HOUR_MILLIS = 3_600_000L
    private const val DAY_MILLIS = 86_400_000L

    /**
     * Calcula el siguiente instante futuro a partir de [baseTriggerMillis] según [type] y [interval].
     * Retorna null si la tarea es de una sola vez ([RecurrenceType.NONE]).
     */
    fun calculateNextTrigger(
        baseTriggerMillis: Long,
        type: RecurrenceType,
        interval: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (type == RecurrenceType.NONE) return null
        val safeInterval = interval.coerceAtLeast(1)

        var next = addInterval(baseTriggerMillis, type, safeInterval)
        // Si el dispositivo estuvo apagado o el disparo se retrasó, avanza hasta superar nowMillis
        var guard = 0
        while (next <= nowMillis && guard < 10_000) {
            next = addInterval(next, type, safeInterval)
            guard++
        }
        return next
    }

    /**
     * Asegura que una fecha inicial seleccionada sea válida para programar una alarma.
     * Si es periódica y cayó en el pasado, avanza al próximo ciclo futuro; si es única, retorna tal cual.
     */
    fun normalizeInitialTrigger(
        selectedMillis: Long,
        type: RecurrenceType,
        interval: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (selectedMillis > nowMillis || type == RecurrenceType.NONE) {
            return selectedMillis
        }
        return calculateNextTrigger(selectedMillis, type, interval, nowMillis) ?: selectedMillis
    }

    private fun addInterval(fromMillis: Long, type: RecurrenceType, interval: Int): Long {
        return when (type) {
            RecurrenceType.NONE -> fromMillis
            RecurrenceType.CUSTOM_MINUTES -> fromMillis + interval * MINUTE_MILLIS
            RecurrenceType.HOURLY -> fromMillis + interval * HOUR_MILLIS
            RecurrenceType.DAILY -> fromMillis + interval * DAY_MILLIS
            RecurrenceType.WEEKLY -> fromMillis + interval * 7L * DAY_MILLIS
            RecurrenceType.MONTHLY -> {
                val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
                cal.add(Calendar.MONTH, interval)
                cal.timeInMillis
            }
        }
    }
}
