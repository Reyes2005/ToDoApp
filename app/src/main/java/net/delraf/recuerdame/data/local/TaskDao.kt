package net.delraf.recuerdame.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Objeto de Acceso a Datos (DAO) para ejecutar operaciones CRUD, consultas de recordatorios
 * y respaldo masivo sobre la tabla "tasks".
 */
@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY is_completed ASC, updated_at DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE is_reminder_enabled = 1 AND is_completed = 0 AND reminder_time_millis IS NOT NULL")
    suspend fun getTasksWithActiveReminders(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long>

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET is_completed = :isCompleted, updated_at = :updatedAt WHERE id = :taskId")
    suspend fun updateCompletionStatus(
        taskId: Long,
        isCompleted: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE tasks SET reminder_time_millis = :reminderTimeMillis, " +
            "is_reminder_enabled = :isEnabled, updated_at = :updatedAt WHERE id = :taskId"
    )
    suspend fun updateReminderSchedule(
        taskId: Long,
        reminderTimeMillis: Long?,
        isEnabled: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Transaction
    suspend fun replaceAllTasks(tasks: List<TaskEntity>): List<Long> {
        deleteAllTasks()
        return if (tasks.isEmpty()) emptyList() else insertTasks(tasks)
    }
}
