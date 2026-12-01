package net.delraf.recuerdame.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.delraf.recuerdame.backup.BackupManager
import net.delraf.recuerdame.backup.BackupOperationResult
import net.delraf.recuerdame.backup.ImportMode
import net.delraf.recuerdame.data.local.AppSettings
import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.data.local.SettingsRepository
import net.delraf.recuerdame.data.local.TaskEntity
import net.delraf.recuerdame.data.local.TaskRepository
import net.delraf.recuerdame.data.local.ThemeMode
import net.delraf.recuerdame.data.remote.DelrafApiClient
import net.delraf.recuerdame.data.remote.MotdDisplayMode
import net.delraf.recuerdame.data.remote.MotdPolicy
import net.delraf.recuerdame.data.remote.ServerResult
import net.delraf.recuerdame.data.remote.UpdateRepository
import net.delraf.recuerdame.reminders.RecurrenceCalculator
import net.delraf.recuerdame.reminders.ReminderScheduler
import java.io.InputStream
import java.io.OutputStream

/**
 * ViewModel principal de RecuerdaME bajo el patrón MVVM.
 * Orquesta tareas, recordatorios periódicos, consultas a delraf.net, respaldos ZIP y preferencias.
 */
class MainViewModel(
    private val repository: TaskRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val apiClient: DelrafApiClient,
    private val updateRepository: UpdateRepository,
    private val autoSyncOnStart: Boolean = true,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var initialStartupSyncDone = false

    init {
        observeTasks()
        observeSettings()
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

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settings.collect { prefs ->
                _uiState.update { it.copy(settings = prefs) }
                if (autoSyncOnStart && !initialStartupSyncDone) {
                    initialStartupSyncDone = true
                    runStartupRemoteChecks(prefs)
                }
            }
        }
    }

    private fun runStartupRemoteChecks(prefs: AppSettings) {
        if (prefs.checkUpdatesOnLaunch) {
            checkForUpdates(openDialog = false, isDarkTheme = prefs.themeMode == ThemeMode.DARK)
        }
        if (prefs.motdDisplayMode != MotdDisplayMode.NEVER) {
            fetchMotdOnStartup(prefs)
        }
    }

    // --- Búsqueda y filtros ---

    fun onFilterChange(newFilter: TaskFilter) {
        _uiState.update { it.copy(filter = newFilter) }
    }

    fun toggleSearch() {
        _uiState.update {
            val nextActive = !it.isSearchActive
            it.copy(
                isSearchActive = nextActive,
                searchQuery = if (nextActive) it.searchQuery else ""
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    // --- Formulario de tareas y recordatorios ---

    private fun defaultFutureReminderMillis(now: Long = System.currentTimeMillis()): Long {
        return ((now + 3_600_000L) / 60_000L) * 60_000L
    }

    fun openNewTaskDialog() {
        val defaultReminder = defaultFutureReminderMillis()
        _uiState.update {
            it.copy(
                isFormDialogVisible = true,
                editingTask = null,
                titleInput = "",
                descriptionInput = "",
                titleError = null,
                isReminderEnabledInput = false,
                reminderTimeInput = defaultReminder,
                recurrenceTypeInput = RecurrenceType.NONE,
                recurrenceIntervalInput = "1",
                reminderError = null
            )
        }
    }

    fun openEditTaskDialog(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val storedTime = task.reminderTimeMillis
        val initialReminder = if (storedTime != null && storedTime > now) {
            storedTime
        } else {
            defaultFutureReminderMillis(now)
        }
        _uiState.update {
            it.copy(
                isFormDialogVisible = true,
                editingTask = task,
                titleInput = task.title,
                descriptionInput = task.description,
                titleError = null,
                isReminderEnabledInput = task.isReminderEnabled,
                reminderTimeInput = initialReminder,
                recurrenceTypeInput = task.recurrence,
                recurrenceIntervalInput = task.recurrenceInterval.coerceAtLeast(1).toString(),
                reminderError = null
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
                titleError = null,
                reminderError = null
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

    fun onReminderEnabledChange(enabled: Boolean) {
        val now = System.currentTimeMillis()
        _uiState.update {
            val validTime = it.reminderTimeInput?.takeIf { time -> time > now }
                ?: defaultFutureReminderMillis(now)
            it.copy(
                isReminderEnabledInput = enabled,
                reminderTimeInput = validTime,
                reminderError = null
            )
        }
    }

    fun onReminderTimeChange(timeMillis: Long) {
        val isPast = timeMillis <= System.currentTimeMillis()
        _uiState.update {
            it.copy(
                reminderTimeInput = timeMillis,
                reminderError = if (isPast) {
                    "Elige una fecha y hora a partir del momento actual."
                } else {
                    null
                }
            )
        }
    }

    fun onRecurrenceTypeChange(type: RecurrenceType) {
        _uiState.update {
            it.copy(
                recurrenceTypeInput = type,
                reminderError = null
            )
        }
    }

    fun onRecurrenceIntervalChange(intervalText: String) {
        val digitsOnly = intervalText.filter { it.isDigit() }.take(3)
        _uiState.update {
            it.copy(
                recurrenceIntervalInput = digitsOnly,
                reminderError = null
            )
        }
    }

    fun saveTask() {
        val state = _uiState.value
        val cleanTitle = state.titleInput.trim()
        val cleanDescription = state.descriptionInput.trim()

        if (cleanTitle.isEmpty()) {
            _uiState.update {
                it.copy(titleError = "El título de la tarea es obligatorio y no puede estar vacío.")
            }
            return
        }

        val interval = state.recurrenceIntervalInput.toIntOrNull() ?: 0
        if (state.isReminderEnabledInput && state.recurrenceTypeInput != RecurrenceType.NONE && interval <= 0) {
            _uiState.update {
                it.copy(reminderError = "Ingresa un intervalo mayor o igual a 1.")
            }
            return
        }

        val now = System.currentTimeMillis()
        val normalizedReminder = if (state.isReminderEnabledInput) {
            val selected = state.reminderTimeInput ?: defaultFutureReminderMillis(now)
            if (selected <= now) {
                _uiState.update {
                    it.copy(reminderError = "Elige una fecha y hora a partir del momento actual.")
                }
                return
            }
            selected
        } else {
            null
        }

        viewModelScope.launch {
            val editing = state.editingTask
            if (editing == null) {
                val created = repository.addTask(
                    title = cleanTitle,
                    description = cleanDescription,
                    reminderTimeMillis = normalizedReminder,
                    recurrenceType = state.recurrenceTypeInput,
                    recurrenceInterval = interval.coerceAtLeast(1),
                    isReminderEnabled = state.isReminderEnabledInput
                )
                if (created.isReminderEnabled) {
                    reminderScheduler.schedule(created)
                }
                _uiState.update {
                    it.copy(
                        isFormDialogVisible = false,
                        titleInput = "",
                        descriptionInput = "",
                        titleError = null,
                        reminderError = null,
                        userMessage = if (created.isReminderEnabled) {
                            "Tarea y recordatorio guardados correctamente."
                        } else {
                            "Tarea registrada correctamente."
                        }
                    )
                }
            } else {
                val updated = repository.updateTask(
                    editing.copy(
                        title = cleanTitle,
                        description = cleanDescription,
                        reminderTimeMillis = normalizedReminder,
                        recurrenceType = state.recurrenceTypeInput.name,
                        recurrenceInterval = interval.coerceAtLeast(1),
                        isReminderEnabled = state.isReminderEnabledInput
                    )
                )
                if (updated.isReminderEnabled && !updated.isCompleted) {
                    reminderScheduler.schedule(updated)
                } else {
                    reminderScheduler.cancel(updated.id)
                }
                _uiState.update {
                    it.copy(
                        isFormDialogVisible = false,
                        editingTask = null,
                        titleInput = "",
                        descriptionInput = "",
                        titleError = null,
                        reminderError = null,
                        userMessage = "Tarea actualizada correctamente."
                    )
                }
            }
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val updated = repository.toggleTaskCompletion(task)
            if (updated.isCompleted) {
                reminderScheduler.cancel(updated.id)
            } else if (updated.isReminderEnabled && updated.reminderTimeMillis != null) {
                val now = System.currentTimeMillis()
                val next = RecurrenceCalculator.normalizeInitialTrigger(
                    selectedMillis = updated.reminderTimeMillis,
                    type = updated.recurrence,
                    interval = updated.recurrenceInterval,
                    nowMillis = now
                )
                if (next > now) {
                    val rescheduled = updated.copy(reminderTimeMillis = next)
                    repository.updateReminderSchedule(updated.id, next, true)
                    reminderScheduler.schedule(rescheduled)
                }
            }
            val feedback = if (updated.isCompleted) {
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
            reminderScheduler.cancel(taskToDelete.id)
            repository.deleteTask(taskToDelete)
            _uiState.update {
                it.copy(
                    taskPendingDeletion = null,
                    userMessage = "Tarea eliminada permanentemente."
                )
            }
        }
    }

    // --- Actualizaciones y Changelog Web ---

    fun checkForUpdates(openDialog: Boolean = true, isDarkTheme: Boolean = false) {
        viewModelScope.launch {
            if (openDialog) {
                _uiState.update {
                    it.copy(
                        isUpdateDialogVisible = true,
                        updateCheckState = UpdateCheckUiState.Loading
                    )
                }
            }

            val result = updateRepository.checkForUpdates(darkTheme = isDarkTheme)
            settingsRepository.updateLastUpdateCheck(System.currentTimeMillis())

            when (result) {
                is ServerResult.Success -> {
                    val payload = result.data
                    val nextState = if (payload.isUpdateAvailable) {
                        UpdateCheckUiState.Available(payload)
                    } else {
                        UpdateCheckUiState.UpToDate(payload)
                    }
                    _uiState.update {
                        it.copy(
                            updateCheckState = nextState,
                            isUpdateDialogVisible = openDialog || it.isUpdateDialogVisible
                        )
                    }
                }
                else -> {
                    if (openDialog) {
                        _uiState.update {
                            it.copy(updateCheckState = UpdateCheckUiState.Error(result.toUserMessage()))
                        }
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        val current = _uiState.value.updateCheckState
        if (current is UpdateCheckUiState.Idle) {
            val dark = _uiState.value.settings.themeMode == ThemeMode.DARK
            checkForUpdates(openDialog = true, isDarkTheme = dark)
        } else {
            _uiState.update { it.copy(isUpdateDialogVisible = true) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update {
            it.copy(isUpdateDialogVisible = false)
        }
    }

    // --- Mensaje del Día (MOTD) ---

    private fun fetchMotdOnStartup(prefs: AppSettings) {
        viewModelScope.launch {
            when (val result = apiClient.fetchMotd()) {
                is ServerResult.Success -> {
                    val motd = result.data
                    val show = MotdPolicy.shouldShowAutomatically(
                        mode = prefs.motdDisplayMode,
                        motd = motd,
                        lastSeenMotdId = prefs.lastSeenMotdId,
                        lastSeenMotdUpdatedAt = prefs.lastSeenMotdUpdatedAt
                    )
                    if (show) {
                        _uiState.update { it.copy(motdBanner = motd) }
                    }
                }
                else -> Unit // En arranque automático no interrumpimos la experiencia offline
            }
        }
    }

    fun dismissMotdBanner() {
        val motd = _uiState.value.motdBanner ?: return
        _uiState.update { it.copy(motdBanner = null) }
        viewModelScope.launch {
            settingsRepository.markMotdSeen(motd.id, motd.updatedAt)
        }
    }

    fun fetchMotdManually() {
        viewModelScope.launch {
            _uiState.update { it.copy(motdDialogState = MotdUiState.Loading) }
            when (val result = apiClient.fetchMotd()) {
                is ServerResult.Success -> {
                    val motd = result.data
                    settingsRepository.markMotdSeen(motd.id, motd.updatedAt)
                    _uiState.update {
                        it.copy(
                            motdDialogState = MotdUiState.Visible(motd),
                            motdBanner = motd
                        )
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(motdDialogState = MotdUiState.Error(result.toUserMessage()))
                    }
                }
            }
        }
    }

    fun dismissMotdDialog() {
        _uiState.update { it.copy(motdDialogState = MotdUiState.Hidden) }
    }

    // --- Respaldos (Exportar / Importar ZIP) ---

    fun exportBackup(outputStream: OutputStream) {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                val snapshot = repository.getAllTasksSnapshot()
                outputStream.use { stream ->
                    BackupManager.exportToStream(snapshot, stream)
                }
            }
            when (result) {
                is BackupOperationResult.Success -> {
                    settingsRepository.updateLastBackupTimestamp(System.currentTimeMillis())
                    _uiState.update { it.copy(userMessage = result.message) }
                }
                is BackupOperationResult.Error -> {
                    _uiState.update { it.copy(userMessage = result.message) }
                }
            }
        }
    }

    fun previewBackupImport(inputStream: InputStream) {
        viewModelScope.launch {
            val parsed = withContext(ioDispatcher) {
                inputStream.use { BackupManager.readAndValidatePackage(it) }
            }
            parsed.onSuccess { pkg ->
                _uiState.update { it.copy(pendingBackupPackage = pkg) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(userMessage = err.message ?: "No se pudo leer el paquete de respaldo.")
                }
            }
        }
    }

    fun dismissBackupImportDialog() {
        _uiState.update { it.copy(pendingBackupPackage = null) }
    }

    fun confirmBackupImport(mode: ImportMode) {
        val pkg = _uiState.value.pendingBackupPackage ?: return
        viewModelScope.launch {
            if (mode == ImportMode.REPLACE) {
                repository.getAllTasksSnapshot().forEach { reminderScheduler.cancel(it.id) }
            }
            val importedCount = repository.importTasks(
                tasks = pkg.tasks,
                replaceExisting = mode == ImportMode.REPLACE
            )
            // Reprogramar recordatorios activos recién importados
            val now = System.currentTimeMillis()
            val activeTasks = repository.getTasksWithActiveReminders()
            for (task in activeTasks) {
                val trigger = task.reminderTimeMillis ?: continue
                val normalized = RecurrenceCalculator.normalizeInitialTrigger(
                    selectedMillis = trigger,
                    type = task.recurrence,
                    interval = task.recurrenceInterval,
                    nowMillis = now
                )
                if (normalized > now) {
                    if (normalized != trigger) {
                        repository.updateReminderSchedule(task.id, normalized, true)
                    }
                    reminderScheduler.schedule(task.copy(reminderTimeMillis = normalized))
                } else {
                    repository.updateReminderSchedule(task.id, trigger, false)
                }
            }
            _uiState.update {
                it.copy(
                    pendingBackupPackage = null,
                    userMessage = "¡Listo! Se restauraron $importedCount tarea(s) desde tu copia de seguridad."
                )
            }
        }
    }

    // --- Preferencias y Legal ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setCheckUpdatesOnLaunch(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCheckUpdatesOnLaunch(enabled) }
    }

    fun setMotdDisplayMode(mode: MotdDisplayMode) {
        viewModelScope.launch {
            settingsRepository.setMotdDisplayMode(mode)
            if (mode == MotdDisplayMode.NEVER) {
                _uiState.update { it.copy(motdBanner = null) }
            }
        }
    }

    fun showLegalDocument(type: LegalDocumentType) {
        _uiState.update { it.copy(visibleLegalDocument = type) }
    }

    fun dismissLegalDocument() {
        _uiState.update { it.copy(visibleLegalDocument = null) }
    }

    fun reportUserMessage(message: String) {
        _uiState.update { it.copy(userMessage = message) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}

class MainViewModelFactory(
    private val repository: TaskRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val apiClient: DelrafApiClient,
    private val updateRepository: UpdateRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(
                repository = repository,
                settingsRepository = settingsRepository,
                reminderScheduler = reminderScheduler,
                apiClient = apiClient,
                updateRepository = updateRepository
            ) as T
        }
        throw IllegalArgumentException("Clase ViewModel desconocida: ${modelClass.name}")
    }
}
