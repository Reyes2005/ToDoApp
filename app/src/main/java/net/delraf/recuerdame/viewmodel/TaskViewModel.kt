package net.delraf.recuerdame.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.delraf.recuerdame.data.local.TaskEntity
import net.delraf.recuerdame.data.local.TaskRepository

class TaskViewModel(private val repository: TaskRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(TaskUiState())
    val uiState: StateFlow<TaskUiState> = _uiState.asStateFlow()

    init {
        observeTasks()
    }

    private fun observeTasks() {
        viewModelScope.launch {
            repository.allTasks.collect { storedTasks ->
                _uiState.update { current ->
                    current.copy(
                        tasks = storedTasks,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onFilterChange(newFilter: TaskFilter) {
        _uiState.update { it.copy(filter = newFilter) }
    }

    fun openNewTaskDialog() {
        _uiState.update {
            it.copy(
                isFormDialogVisible = true,
                editingTask = null,
                titleInput = "",
                descriptionInput = "",
                titleError = null
            )
        }
    }

    fun openEditTaskDialog(task: TaskEntity) {
        _uiState.update {
            it.copy(
                isFormDialogVisible = true,
                editingTask = task,
                titleInput = task.title,
                descriptionInput = task.description,
                titleError = null
            )
        }
    }

    fun dismissFormDialog() {
        _uiState.update {
            it.copy(
                isFormDialogVisible = false,
                editingTask = null,
                titleInput = "",
                descriptionInput = "",
                titleError = null
            )
        }
    }

    fun onTitleChange(newTitle: String) {
        _uiState.update {
            it.copy(
                titleInput = newTitle,
                titleError = if (newTitle.isNotBlank()) null else it.titleError
            )
        }
    }

    fun onDescriptionChange(newDescription: String) {
        _uiState.update { it.copy(descriptionInput = newDescription) }
    }

    fun saveTask() {
        val currentState = _uiState.value
        val cleanTitle = currentState.titleInput.trim()
        val cleanDescription = currentState.descriptionInput.trim()

        if (cleanTitle.isEmpty()) {
            _uiState.update {
                it.copy(titleError = "El título de la tarea es obligatorio y no puede estar vacío.")
            }
            return
        }

        viewModelScope.launch {
            val editing = currentState.editingTask
            if (editing == null) {
                repository.addTask(title = cleanTitle, description = cleanDescription)
                _uiState.update {
                    it.copy(
                        isFormDialogVisible = false,
                        titleInput = "",
                        descriptionInput = "",
                        titleError = null,
                        userMessage = "Tarea registrada correctamente."
                    )
                }
            } else {
                repository.updateTask(
                    editing.copy(
                        title = cleanTitle,
                        description = cleanDescription
                    )
                )
                _uiState.update {
                    it.copy(
                        isFormDialogVisible = false,
                        editingTask = null,
                        titleInput = "",
                        descriptionInput = "",
                        titleError = null,
                        userMessage = "Tarea actualizada correctamente."
                    )
                }
            }
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
            val feedback = if (!task.isCompleted) {
                "Tarea marcada como completada."
            } else {
                "Tarea marcada como pendiente."
            }
            _uiState.update { it.copy(userMessage = feedback) }
        }
    }

    fun requestDeleteConfirmation(task: TaskEntity) {
        _uiState.update { it.copy(taskPendingDeletion = task) }
    }

    fun cancelDeleteConfirmation() {
        _uiState.update { it.copy(taskPendingDeletion = null) }
    }

    fun confirmDeleteTask() {
        val taskToDelete = _uiState.value.taskPendingDeletion ?: return
        viewModelScope.launch {
            repository.deleteTask(taskToDelete)
            _uiState.update {
                it.copy(
                    taskPendingDeletion = null,
                    userMessage = "Tarea eliminada permanentemente."
                )
            }
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}

class TaskViewModelFactory(private val repository: TaskRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            return TaskViewModel(repository) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}
