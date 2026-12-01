package net.delraf.recuerdame.data.local

/**
 * Tipos de periodicidad soportados para los recordatorios de tareas en RecuerdaME.
 */
enum class RecurrenceType(val displayName: String, val unitLabel: String) {
    NONE("Una sola vez", ""),
    CUSTOM_MINUTES("Cada cierto tiempo (minutos)", "minuto(s)"),
    HOURLY("Cada hora(s)", "hora(s)"),
    DAILY("Diariamente", "día(s)"),
    WEEKLY("Semanalmente", "semana(s)"),
    MONTHLY("Mensualmente", "mes(es)");

    fun formatInterval(interval: Int): String {
        val safeInterval = interval.coerceAtLeast(1)
        return when (this) {
            NONE -> "Una sola vez"
            CUSTOM_MINUTES -> if (safeInterval == 1) "Cada minuto" else "Cada $safeInterval minutos"
            HOURLY -> if (safeInterval == 1) "Cada hora" else "Cada $safeInterval horas"
            DAILY -> if (safeInterval == 1) "Todos los días" else "Cada $safeInterval días"
            WEEKLY -> if (safeInterval == 1) "Cada semana" else "Cada $safeInterval semanas"
            MONTHLY -> if (safeInterval == 1) "Cada mes" else "Cada $safeInterval meses"
        }
    }

    companion object {
        fun fromStored(value: String?): RecurrenceType {
            return entries.firstOrNull { it.name == value } ?: NONE
        }
    }
}
