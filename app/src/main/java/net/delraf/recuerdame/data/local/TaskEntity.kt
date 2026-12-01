package net.delraf.recuerdame.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entidad de Room que representa la tabla "tasks" en la base de datos local SQLite (v2).
 * Incluye soporte para recordatorios programados por fecha/hora y repetición periódica.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "description")
    val description: String = "",

    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "reminder_time_millis")
    val reminderTimeMillis: Long? = null,

    @ColumnInfo(name = "recurrence_type")
    val recurrenceType: String = RecurrenceType.NONE.name,

    @ColumnInfo(name = "recurrence_interval")
    val recurrenceInterval: Int = 1,

    @ColumnInfo(name = "is_reminder_enabled")
    val isReminderEnabled: Boolean = false
) {
    val recurrence: RecurrenceType
        get() = RecurrenceType.fromStored(recurrenceType)
}
