package net.delraf.recuerdame.viewmodel

import net.delraf.recuerdame.data.local.TaskEntity

enum class TaskFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    COMPLETED("Completadas")
}

data class TaskUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val filter: TaskFilter = TaskFilter.ALL,
    val isLoading: Boolean = true,
    val isFormDialogVisible: Boolean = false,
    val editingTask: TaskEntity? = null,
    val titleInput: String = "",
    val descriptionInput: String = "",
    val titleError: String? = null,
    val taskPendingDeletion: TaskEntity? = null,
    val userMessage: String? = null
) {
    val filteredTasks: List<TaskEntity>
        get() = when (filter) {
            TaskFilter.ALL -> tasks
            TaskFilter.PENDING -> tasks.filter { !it.isCompleted }
            TaskFilter.COMPLETED -> tasks.filter { it.isCompleted }
        }

    val totalCount: Int
        get() = tasks.size

    val completedCount: Int
        get() = tasks.count { it.isCompleted }

    val pendingCount: Int
        get() = tasks.count { !it.isCompleted }
}
