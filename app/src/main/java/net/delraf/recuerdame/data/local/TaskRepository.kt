package net.delraf.recuerdame.data.local

import kotlinx.coroutines.flow.Flow

/**
 * PATRÓN DE DISEÑO: REPOSITORY (Estructural / Arquitectura de Datos)
 * Define un contrato único de acceso a los datos para la capa de presentación (ViewModel)
 * y los receptores de alarmas, desacoplando por completo la lógica de negocio del motor
 * de persistencia concreto (Room/SQLite o implementaciones falsas en pruebas unitarias).
 */
interface TaskRepository {
    val allTasks: Flow<List<TaskEntity>>
    suspend fun getAllTasksSnapshot(): List<TaskEntity>
    suspend fun getTasksWithActiveReminders(): List<TaskEntity>
    suspend fun getTaskById(taskId: Long): TaskEntity?
    suspend fun addTask(
        title: String,
        description: String,
        reminderTimeMillis: Long? = null,
        recurrenceType: RecurrenceType = RecurrenceType.NONE,
        recurrenceInterval: Int = 1,
        isReminderEnabled: Boolean = false
    ): TaskEntity
    suspend fun updateTask(task: TaskEntity): TaskEntity
    suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity
    suspend fun updateReminderSchedule(taskId: Long, reminderTimeMillis: Long?, isEnabled: Boolean)
    suspend fun deleteTask(task: TaskEntity)
    suspend fun importTasks(tasks: List<TaskEntity>, replaceExisting: Boolean): Int
}

/**
 * Implementación concreta del patrón Repository respaldada por Room DAO.
 * Normaliza entradas, gestiona marcas de tiempo y coordina operaciones transaccionales.
 */
class RoomTaskRepository(private val taskDao: TaskDao) : TaskRepository {

    override val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    override suspend fun getAllTasksSnapshot(): List<TaskEntity> {
        return taskDao.getAllTasksSnapshot()
    }

    override suspend fun getTasksWithActiveReminders(): List<TaskEntity> {
        return taskDao.getTasksWithActiveReminders()
    }

    override suspend fun getTaskById(taskId: Long): TaskEntity? {
        return taskDao.getTaskById(taskId)
    }

    override suspend fun addTask(
        title: String,
        description: String,
        reminderTimeMillis: Long?,
        recurrenceType: RecurrenceType,
        recurrenceInterval: Int,
        isReminderEnabled: Boolean
    ): TaskEntity {
        val now = System.currentTimeMillis()
        val safeEnabled = isReminderEnabled && reminderTimeMillis != null
        val entity = TaskEntity(
            title = title.trim(),
            description = description.trim(),
            isCompleted = false,
            createdAt = now,
            updatedAt = now,
            reminderTimeMillis = if (safeEnabled) reminderTimeMillis else null,
            recurrenceType = recurrenceType.name,
            recurrenceInterval = recurrenceInterval.coerceAtLeast(1),
            isReminderEnabled = safeEnabled
        )
        val generatedId = taskDao.insertTask(entity)
        return entity.copy(id = generatedId)
    }

    override suspend fun updateTask(task: TaskEntity): TaskEntity {
        val safeEnabled = task.isReminderEnabled && task.reminderTimeMillis != null
        val updated = task.copy(
            title = task.title.trim(),
            description = task.description.trim(),
            updatedAt = System.currentTimeMillis(),
            reminderTimeMillis = if (safeEnabled) task.reminderTimeMillis else null,
            recurrenceInterval = task.recurrenceInterval.coerceAtLeast(1),
            isReminderEnabled = safeEnabled
        )
        taskDao.updateTask(updated)
        return updated
    }

    override suspend fun toggleTaskCompletion(task: TaskEntity): TaskEntity {
        val now = System.currentTimeMillis()
        val newCompleted = !task.isCompleted
        taskDao.updateCompletionStatus(
            taskId = task.id,
            isCompleted = newCompleted,
            updatedAt = now
        )
        return task.copy(isCompleted = newCompleted, updatedAt = now)
    }

    override suspend fun updateReminderSchedule(
        taskId: Long,
        reminderTimeMillis: Long?,
        isEnabled: Boolean
    ) {
        taskDao.updateReminderSchedule(
            taskId = taskId,
            reminderTimeMillis = reminderTimeMillis,
            isEnabled = isEnabled,
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }

    override suspend fun importTasks(tasks: List<TaskEntity>, replaceExisting: Boolean): Int {
        val sanitized = tasks.map { incoming ->
            incoming.copy(
                id = 0L,
                title = incoming.title.trim(),
                description = incoming.description.trim(),
                recurrenceType = RecurrenceType.fromStored(incoming.recurrenceType).name,
                recurrenceInterval = incoming.recurrenceInterval.coerceAtLeast(1),
                isReminderEnabled = incoming.isReminderEnabled && incoming.reminderTimeMillis != null && !incoming.isCompleted
            )
        }.filter { it.title.isNotEmpty() }

        if (replaceExisting) {
            taskDao.replaceAllTasks(sanitized)
            return sanitized.size
        }

        val existingKeys = taskDao.getAllTasksSnapshot()
            .map { "${it.title.lowercase()}|${it.description.lowercase()}|${it.createdAt}" }
            .toHashSet()

        val toInsert = sanitized.filter { candidate ->
            val key = "${candidate.title.lowercase()}|${candidate.description.lowercase()}|${candidate.createdAt}"
            existingKeys.add(key)
        }
        if (toInsert.isNotEmpty()) {
            taskDao.insertTasks(toInsert)
        }
        return toInsert.size
    }
}
