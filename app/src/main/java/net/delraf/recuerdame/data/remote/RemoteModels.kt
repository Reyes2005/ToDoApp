package net.delraf.recuerdame.data.remote

/**
 * Información de actualización publicada en update.json de delraf.net.
 */
data class UpdateInfo(
    val enabled: Boolean,
    val latestVersionCode: Int,
    val latestVersionName: String,
    val minSupportedVersionCode: Int,
    val apkUrl: String,
    val sha256: String?,
    val changelogUrl: String?,
    val changelogMarkdown: String?,
    val releaseDate: String?,
    val isMandatory: Boolean
) {
    fun hasNewerVersion(currentVersionCode: Int): Boolean {
        return enabled && latestVersionCode > currentVersionCode
    }

    fun isVersionBelowMinimum(currentVersionCode: Int): Boolean {
        return enabled && currentVersionCode < minSupportedVersionCode
    }
}

/**
 * Resultado completo al consultar actualizaciones junto con el changelog renderizado a HTML.
 */
data class UpdateCheckPayload(
    val updateInfo: UpdateInfo,
    val isUpdateAvailable: Boolean,
    val changelogHtml: String
)

/**
 * Modelo del Mensaje del Día (MOTD) publicado en motd.json de delraf.net.
 */
data class MotdInfo(
    val enabled: Boolean,
    val id: String,
    val title: String,
    val message: String,
    val type: MotdType,
    val updatedAt: String,
    val expiresAt: String?
)

enum class MotdType {
    INFO,
    TIP,
    WARNING,
    CELEBRATION;

    companion object {
        fun fromString(raw: String?): MotdType {
            return when (raw?.trim()?.lowercase()) {
                "tip", "consejo" -> TIP
                "warning", "aviso", "alerta" -> WARNING
                "celebration", "evento", "novedad" -> CELEBRATION
                else -> INFO
            }
        }
    }
}

/**
 * Estado de descarga de un APK de actualización.
 */
sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(val progressPercent: Int) : ApkDownloadState()
    data class Downloaded(val filePath: String) : ApkDownloadState()
    data class Failed(val errorMessage: String) : ApkDownloadState()
}
