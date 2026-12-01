package net.delraf.recuerdame.viewmodel

import net.delraf.recuerdame.backup.ParsedBackupPackage
import net.delraf.recuerdame.data.local.AppSettings
import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.data.local.TaskEntity
import net.delraf.recuerdame.data.remote.ApkDownloadState
import net.delraf.recuerdame.data.remote.MotdInfo
import net.delraf.recuerdame.data.remote.UpdateCheckPayload

enum class TaskFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    COMPLETED("Completadas"),
    WITH_REMINDER("Con recordatorio")
}

enum class LegalDocumentType(val title: String) {
    PRIVACY("Política de Privacidad"),
    TERMS("Términos y Condiciones")
}

sealed class UpdateCheckUiState {
    data object Idle : UpdateCheckUiState()
    data object Loading : UpdateCheckUiState()
    data class Available(val payload: UpdateCheckPayload) : UpdateCheckUiState()
    data class UpToDate(val payload: UpdateCheckPayload) : UpdateCheckUiState()
    data class Error(val message: String) : UpdateCheckUiState()
}

sealed class MotdUiState {
    data object Hidden : MotdUiState()
    data object Loading : MotdUiState()
    data class Visible(val motd: MotdInfo) : MotdUiState()
    data class Error(val message: String) : MotdUiState()
}

data class MainUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val filter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isLoading: Boolean = true,

    // Formulario de tarea y recordatorio
    val isFormDialogVisible: Boolean = false,
    val editingTask: TaskEntity? = null,
    val titleInput: String = "",
    val descriptionInput: String = "",
    val titleError: String? = null,
    val isReminderEnabledInput: Boolean = false,
    val reminderTimeInput: Long? = null,
    val recurrenceTypeInput: RecurrenceType = RecurrenceType.NONE,
    val recurrenceIntervalInput: String = "1",
    val reminderError: String? = null,

    // Eliminación
    val taskPendingDeletion: TaskEntity? = null,

    // Actualizaciones y changelog web
    val updateCheckState: UpdateCheckUiState = UpdateCheckUiState.Idle,
    val isUpdateDialogVisible: Boolean = false,
    val apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,

    // Mensaje del Día (MOTD)
    val motdBanner: MotdInfo? = null,
    val motdDialogState: MotdUiState = MotdUiState.Hidden,

    // Respaldos
    val pendingBackupPackage: ParsedBackupPackage? = null,

    // Documentos legales
    val visibleLegalDocument: LegalDocumentType? = null,

    // Preferencias persistentes
    val settings: AppSettings = AppSettings(),

    // Notificación temporal
    val userMessage: String? = null
) {
    val filteredTasks: List<TaskEntity>
        get() {
            val byFilter = when (filter) {
                TaskFilter.ALL -> tasks
                TaskFilter.PENDING -> tasks.filter { !it.isCompleted }
                TaskFilter.COMPLETED -> tasks.filter { it.isCompleted }
                TaskFilter.WITH_REMINDER -> tasks.filter { it.isReminderEnabled && !it.isCompleted }
            }
            val cleanQuery = searchQuery.trim()
            if (cleanQuery.isEmpty()) return byFilter
            return byFilter.filter {
                it.title.contains(cleanQuery, ignoreCase = true) ||
                    it.description.contains(cleanQuery, ignoreCase = true)
            }
        }

    val totalCount: Int get() = tasks.size
    val completedCount: Int get() = tasks.count { it.isCompleted }
    val pendingCount: Int get() = tasks.count { !it.isCompleted }
    val activeRemindersCount: Int get() = tasks.count { it.isReminderEnabled && !it.isCompleted }
    val completionProgress: Float
        get() = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()

    val hasUpdateBadge: Boolean
        get() = updateCheckState is UpdateCheckUiState.Available
}
