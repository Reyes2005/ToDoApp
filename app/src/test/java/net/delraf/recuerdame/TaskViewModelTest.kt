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
import net.delraf.recuerdame.data.local.RoomTaskRepository
import net.delraf.recuerdame.data.local.TaskDao
import net.delraf.recuerdame.data.local.TaskEntity
import net.delraf.recuerdame.viewmodel.TaskFilter
import net.delraf.recuerdame.viewmodel.TaskViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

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

    override suspend fun insertTasks(tasks: List<TaskEntity>): List<Long> {
        return tasks.map { insertTask(it) }
    }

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

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeTaskDao
    private lateinit var repository: RoomTaskRepository
    private lateinit var viewModel: TaskViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dao = FakeTaskDao()
        repository = RoomTaskRepository(dao)
        viewModel = TaskViewModel(repository)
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
    fun registrarYConsultarTarea_almacenaCorrectamenteTituloYDescripcion() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Implementar Room Database")
        viewModel.onDescriptionChange("Configurar Entity, DAO y Repository con Flow")
        viewModel.saveTask()

        val state = viewModel.uiState.value
        assertFalse(state.isFormDialogVisible)
        assertNull(state.titleError)
        assertEquals(1, state.totalCount)
        assertEquals("Implementar Room Database", state.tasks.first().title)
        assertEquals("Configurar Entity, DAO y Repository con Flow", state.tasks.first().description)
        assertFalse(state.tasks.first().isCompleted)
    }

    @Test
    fun editarTareaExistente_actualizaTituloYDescripcion() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Tarea original")
        viewModel.onDescriptionChange("Descripción original")
        viewModel.saveTask()

        val createdTask = viewModel.uiState.value.tasks.first()

        viewModel.openEditTaskDialog(createdTask)
        viewModel.onTitleChange("Tarea editada en MVVM")
        viewModel.onDescriptionChange("Descripción actualizada")
        viewModel.saveTask()

        val updatedTask = viewModel.uiState.value.tasks.first()
        assertEquals(createdTask.id, updatedTask.id)
        assertEquals("Tarea editada en MVVM", updatedTask.title)
        assertEquals("Descripción actualizada", updatedTask.description)
    }

    @Test
    fun marcarYDesmarcarTarea_actualizaEstadoCompletadoYFiltros() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Probar filtros de estado")
        viewModel.saveTask()

        val task = viewModel.uiState.value.tasks.first()
        assertFalse(task.isCompleted)
        assertEquals(1, viewModel.uiState.value.pendingCount)
        assertEquals(0, viewModel.uiState.value.completedCount)

        viewModel.toggleTaskCompletion(task)
        val completedTask = viewModel.uiState.value.tasks.first()
        assertTrue(completedTask.isCompleted)
        assertEquals(0, viewModel.uiState.value.pendingCount)
        assertEquals(1, viewModel.uiState.value.completedCount)

        viewModel.onFilterChange(TaskFilter.PENDING)
        assertTrue(viewModel.uiState.value.filteredTasks.isEmpty())

        viewModel.onFilterChange(TaskFilter.COMPLETED)
        assertEquals(1, viewModel.uiState.value.filteredTasks.size)

        viewModel.toggleTaskCompletion(completedTask)
        val pendingAgain = viewModel.uiState.value.tasks.first()
        assertFalse(pendingAgain.isCompleted)
    }

    @Test
    fun eliminarTareaConConfirmacion_cancelaOEliminaSegunConfirmacion() = runTest {
        viewModel.openNewTaskDialog()
        viewModel.onTitleChange("Tarea por eliminar")
        viewModel.saveTask()

        val task = viewModel.uiState.value.tasks.first()

        viewModel.requestDeleteConfirmation(task)
        assertNotNull(viewModel.uiState.value.taskPendingDeletion)
        viewModel.cancelDeleteConfirmation()
        assertNull(viewModel.uiState.value.taskPendingDeletion)
        assertEquals(1, viewModel.uiState.value.totalCount)

        viewModel.requestDeleteConfirmation(task)
        viewModel.confirmDeleteTask()
        assertNull(viewModel.uiState.value.taskPendingDeletion)
        assertEquals(0, viewModel.uiState.value.totalCount)
        assertTrue(viewModel.uiState.value.tasks.isEmpty())
    }
}
