package net.delraf.recuerdame.backup

import net.delraf.recuerdame.data.local.TaskEntity

/**
 * Metadatos incluidos en manifest.json dentro de cada paquete de respaldo ZIP.
 */
data class BackupManifest(
    val formatVersion: Int,
    val appName: String,
    val appVersion: String,
    val exportedAtMillis: Long,
    val taskCount: Int,
    val tasksSha256: String
)

enum class ImportMode(val title: String, val description: String) {
    MERGE(
        title = "Combinar con mis tareas actuales",
        description = "Conserva tus tareas actuales y agrega las de la copia de seguridad sin repetir las que ya tienes."
    ),
    REPLACE(
        title = "Reemplazar todo el listado",
        description = "Sustituye tu lista actual por las tareas guardadas en la copia de seguridad."
    )
}

/**
 * Contenido validado y previsualizable de un paquete de respaldo antes de confirmar su importación.
 */
data class ParsedBackupPackage(
    val manifest: BackupManifest,
    val tasks: List<TaskEntity>
)

sealed class BackupOperationResult {
    data class Success(val message: String, val taskCount: Int) : BackupOperationResult()
    data class Error(val message: String) : BackupOperationResult()
}
