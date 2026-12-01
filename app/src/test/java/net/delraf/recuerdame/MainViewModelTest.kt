package net.delraf.recuerdame

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import net.delraf.recuerdame.backup.BackupManager
import net.delraf.recuerdame.backup.ImportMode
import net.delraf.recuerdame.data.local.AppSettings
import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.data.local.RoomTaskRepository
import net.delraf.recuerdame.data.local.SettingsRepository
import net.delraf.recuerdame.data.local.TaskDao
import net.delraf.recuerdame.data.local.TaskEntity
import net.delraf.recuerdame.data.local.ThemeMode
import net.delraf.recuerdame.data.remote.DelrafApiClient
import net.delraf.recuerdame.data.remote.MotdDisplayMode
import net.delraf.recuerdame.data.remote.NetworkChecker
import net.delraf.recuerdame.data.remote.UpdateRepository
import net.delraf.recuerdame.reminders.ReminderScheduler
import net.delraf.recuerdame.viewmodel.MainViewModel
import net.delraf.recuerdame.viewmodel.TaskFilter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class FakeTaskDao : TaskDao {
    private val items = mutableListOf<TaskEntity>()
    private val flow = MutableStateFlow<List<TaskEntity>>(emptyList())
    private var autoId = 1L

    private fun emitSorted() {
        flow.value = items.sortedWith(
            compareBy<TaskEntity> { it.isCompleted }.thenByDescending { it.updatedAt }
        )
    }

    override fun observeAllTasks(): Flow<List<TaskEntity>> = flow.map { it }

    override suspend fun getAllTasksSnapshot(): List<TaskEntity> = items.toList()

    override suspend fun getTasksWithActiveReminders(): List<TaskEntity> =
        items.filter { it.isReminderEnabled && !it.isCompleted && it.reminderTimeMillis != null }

    override suspend fun getTaskById(taskId: Long): TaskEntity? {
        return items.find { it.id == taskId }
    }

    override suspend fun insertTask(task: TaskEntity): Long {
        val assignedId = if (task.id == 0L) autoId++ else task.id
        val saved = task.copy(id = assignedId)
        items.removeAll { it.id == assignedId }
        items.add(saved)
        emitSorted()
        return assignedId
    }

    override suspend fun insertTasks(tasks: List<TaskEntity>): List<Long> = tasks.map { insertTask(it) }

    override suspend fun updateTask(task: TaskEntity) {
        val index = items.indexOfFirst { it.id == task.id }
        if (index != -1) {
            items[index] = task
            emitSorted()
        }
    }

    override suspend fun updateCompletionStatus(taskId: Long, isCompleted: Boolean, updatedAt: Long) {
        val index = items.indexOfFirst { it.id == taskId }
        if (index != -1) {
            items[index] = items[index].copy(isCompleted = isCompleted, updatedAt = updatedAt)
            emitSorted()
        }
    }

    override suspend fun updateReminderSchedule(
        taskId: Long,
        reminderTimeMillis: Long?,
        isEnabled: Boolean,
        updatedAt: Long
    ) {
        val index = items.indexOfFirst { it.id == taskId }
        if (index != -1) {
            items[index] = items[index].copy(
                reminderTimeMillis = reminderTimeMillis,
                isReminderEnabled = isEnabled,
                updatedAt = updatedAt
            )
            emitSorted()
        }
    }

    override suspend fun deleteTask(task: TaskEntity) {
        items.removeAll { it.id == task.id }
        emitSorted()
    }

    override suspend fun deleteAllTasks() {
        items.clear()
        emitSorted()
    }
}

class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(AppSettings())
    override val settings: Flow<AppSettings> = state

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setCheckUpdatesOnLaunch(enabled: Boolean) {
        state.value = state.value.copy(checkUpdatesOnLaunch = enabled)
    }

    override suspend fun setMotdDisplayMode(mode: MotdDisplayMode) {
        state.value = state.value.copy(motdDisplayMode = mode)
    }

    override suspend fun markMotdSeen(id: String, updatedAt: String) {
        state.value = state.value.copy(lastSeenMotdId = id, lastSeenMotdUpdatedAt = updatedAt)
    }

    override suspend fun updateLastUpdateCheck(timestampMillis: Long) {
        state.value = state.value.copy(lastUpdateCheckMillis = timestampMillis)
    }

    override suspend fun updateLastBackupTimestamp(timestampMillis: Long) {
        state.value = state.value.copy(lastBackupMillis = timestampMillis)
    }
}

class FakeReminderScheduler : ReminderScheduler {
    val scheduledTaskIds = mutableSetOf<Long>()
    val cancelledTaskIds = mutableSetOf<Long>()

    override fun schedule(task: TaskEntity) {
        scheduledTaskIds.add(task.id)
        cancelledTaskIds.remove(task.id)
    }

    override fun cancel(taskId: Long) {
        scheduledTaskIds.remove(taskId)
        cancelledTaskIds.add(taskId)
    }

    override fun canScheduleExactAlarms(): Boolean = true
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeTaskDao
    private lateinit var repository: RoomTaskRepository
    private lateinit var settingsRepository: FakeSettingsRepository
    private lateinit var reminderScheduler: FakeReminderScheduler
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dao = FakeTaskDao()
        repository = RoomTaskRepository(dao)
        settingsRepository = FakeSettingsRepository()
        reminderScheduler = FakeReminderScheduler()
        val offlineClient = DelrafApiClient(
            baseUrl = "https://delraf.net/apps/recuerdame/",
            networkChecker = NetworkChecker { false }
        )
        viewModel = MainViewModel(
            repository = repository,
            settingsRepository = settingsRepository,
            reminderScheduler = reminderScheduler,
            apiClient = offlineClient,
            updateRepository = UpdateRepository(offlineClient),
            autoSyncOnStart = false,
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicial_sinTareas_muestraListaVaciaParaEmptyState() = runTest {
        val state = viewModel.uiState.value
        assertTrue(state.tasks.isEmpty())
        assertEquals(0, state.totalCount)
        assertFalse(state.isLoading)
    }

    @Test
    fun validacionTituloVacio_impideGuardarYMuestraMensajeDeError() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("   ")
        viewModel.onDescriptionChange("Descripción de prueba")
        viewModel.saveTask()

        val state = viewModel.uiState.value
        assertTrue(state.isFormDialogVisible)
        assertNotNull(state.titleError)
        assertEquals(0, state.totalCount)
    }

    @Test
    fun registrarTareaConRecordatorioPeriodico_programaAlarmaYFiltraPorRecordatorio() = runTest {
        val futureTime = System.currentTimeMillis() + 3_600_000L
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Tomar agua")
        viewModel.onDescriptionChange("Recordatorio cada 2 horas")
        viewModel.onReminderEnabledChange(true)
        viewModel.onReminderTimeChange(futureTime)
        viewModel.onRecurrenceTypeChange(RecurrenceType.HOURLY)
        viewModel.onRecurrenceIntervalChange("2")
        viewModel.saveTask()

        val state = viewModel.uiState.value
        assertFalse(state.isFormDialogVisible)
        assertEquals(1, state.totalCount)
        assertEquals(1, state.activeRemindersCount)
        val saved = state.tasks.first()
        assertTrue(saved.isReminderEnabled)
        assertEquals(RecurrenceType.HOURLY, saved.recurrence)
        assertEquals(2, saved.recurrenceInterval)
        assertTrue(reminderScheduler.scheduledTaskIds.contains(saved.id))

        viewModel.onFilterChange(TaskFilter.WITH_REMINDER)
        assertEquals(1, viewModel.uiState.value.filteredTasks.size)

        // Al completar la tarea se cancela su alarma
        viewModel.toggleTaskCompletion(saved)
        assertTrue(reminderScheduler.cancelledTaskIds.contains(saved.id))
        assertEquals(0, viewModel.uiState.value.activeRemindersCount)
    }

    @Test
    fun busquedaPorTexto_filtraPorTituloYDescripcion() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Presentación final")
        viewModel.onDescriptionChange("Preparar diapositivas de RecuerdaME")
        viewModel.saveTask()

        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Comprar pan")
        viewModel.onDescriptionChange("Panadería del centro")
        viewModel.saveTask()

        viewModel.toggleSearch()
        viewModel.onSearchQueryChange("RecuerdaME")
        assertEquals(1, viewModel.uiState.value.filteredTasks.size)
        assertEquals("Presentación final", viewModel.uiState.value.filteredTasks.first().title)
    }

    @Test
    fun eliminarTareaConConfirmacion_cancelaAlarmaYEliminaRegistro() = runTest {
        val futureTime = System.currentTimeMillis() + 7_200_000L
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Tarea con alarma")
        viewModel.onReminderEnabledChange(true)
        viewModel.onReminderTimeChange(futureTime)
        viewModel.saveTask()

        val task = viewModel.uiState.value.tasks.first()
        viewModel.requestDeleteConfirmation(task)
        assertNotNull(viewModel.uiState.value.taskPendingDeletion)
        viewModel.confirmDeleteTask()

        assertNull(viewModel.uiState.value.taskPendingDeletion)
        assertEquals(0, viewModel.uiState.value.totalCount)
        assertTrue(reminderScheduler.cancelledTaskIds.contains(task.id))
    }

    @Test
    fun importarRespaldo_enModoCombinarYReemplazar_actualizaTareas() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Tarea local existente")
        viewModel.saveTask()

        val backupOut = ByteArrayOutputStream()
        val externalTasks = listOf(
            TaskEntity(title = "Tarea importada 1", description = "Desde otro equipo", createdAt = 100L),
            TaskEntity(title = "Tarea importada 2", description = "Con respaldo ZIP", createdAt = 200L)
        )
        BackupManager.exportToStream(externalTasks, backupOut)

        viewModel.previewBackupImport(ByteArrayInputStream(backupOut.toByteArray()))
        assertNotNull(viewModel.uiState.value.pendingBackupPackage)

        viewModel.confirmBackupImport(ImportMode.MERGE)
        assertEquals(3, viewModel.uiState.value.totalCount)

        viewModel.previewBackupImport(ByteArrayInputStream(backupOut.toByteArray()))
        viewModel.confirmBackupImport(ImportMode.REPLACE)
        assertEquals(2, viewModel.uiState.value.totalCount)
    }

    @Test
    fun recordatorioConFechaPasada_impideGuardarTantoUnicoComoPeriodico() = runTest {
        val pastTime = System.currentTimeMillis() - 3_600_000L

        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Recordatorio en el pasado")
        viewModel.onReminderEnabledChange(true)
        viewModel.onReminderTimeChange(pastTime)
        assertNotNull(viewModel.uiState.value.reminderError)

        // Intentar guardar como único
        viewModel.saveTask()
        assertTrue(viewModel.uiState.value.isFormDialogVisible)
        assertNotNull(viewModel.uiState.value.reminderError)
        assertEquals(0, viewModel.uiState.value.totalCount)

        // Intentar guardar como periódico (también debe rechazarse si la fecha/hora inicial es pasada)
        viewModel.onRecurrenceTypeChange(RecurrenceType.DAILY)
        viewModel.saveTask()
        assertTrue(viewModel.uiState.value.isFormDialogVisible)
        assertNotNull(viewModel.uiState.value.reminderError)
        assertEquals(0, viewModel.uiState.value.totalCount)

        // Corregir a fecha futura limpia el error y permite guardar
        val futureTime = System.currentTimeMillis() + 3_600_000L
        viewModel.onReminderTimeChange(futureTime)
        assertNull(viewModel.uiState.value.reminderError)

        viewModel.saveTask()
        assertFalse(viewModel.uiState.value.isFormDialogVisible)
        assertEquals(1, viewModel.uiState.value.totalCount)
        assertTrue(reminderScheduler.scheduledTaskIds.contains(viewModel.uiState.value.tasks.first().id))
    }
}
