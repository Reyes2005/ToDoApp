package net.delraf.recuerdame.data.remote

/**
 * Reglas configurables por el usuario para mostrar el Mensaje del Día (MOTD).
 */
enum class MotdDisplayMode(val label: String, val description: String) {
    ALWAYS("Siempre", "Muestra el mensaje cada vez que abres RecuerdaME."),
    ON_UPDATE("Solo al actualizarse", "Muestra el mensaje únicamente cuando hay un aviso nuevo en delraf.net."),
    NEVER("Nunca", "Oculta la consulta automática al iniciar (puedes consultarlo en Configuración).");

    companion object {
        fun fromStored(raw: String?): MotdDisplayMode {
            return entries.firstOrNull { it.name == raw } ?: ON_UPDATE
        }
    }
}

/**
 * Evalúa si un Mensaje del Día recibido debe mostrarse automáticamente según las preferencias.
 */
object MotdPolicy {

    fun shouldShowAutomatically(
        mode: MotdDisplayMode,
        motd: MotdInfo,
        lastSeenMotdId: String?,
        lastSeenMotdUpdatedAt: String?
    ): Boolean {
        if (!motd.enabled) return false
        return when (mode) {
            MotdDisplayMode.ALWAYS -> true
            MotdDisplayMode.NEVER -> false
            MotdDisplayMode.ON_UPDATE -> {
                motd.id != lastSeenMotdId || motd.updatedAt != lastSeenMotdUpdatedAt
            }
        }
    }
}
