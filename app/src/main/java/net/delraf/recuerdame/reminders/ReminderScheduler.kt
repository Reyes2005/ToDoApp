package net.delraf.recuerdame.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import net.delraf.recuerdame.data.local.TaskEntity

/**
 * Contrato para programar o cancelar recordatorios de tareas,
 * permitiendo sustituirlo por un doble de prueba en tests unitarios.
 */
interface ReminderScheduler {
    fun schedule(task: TaskEntity)
    fun cancel(taskId: Long)
    fun canScheduleExactAlarms(): Boolean
}

/**
 * Implementación sobre [AlarmManager] con soporte para alarmas exactas (API 31+)
 * y degradación segura a [AlarmManager.setAndAllowWhileIdle] cuando el permiso no está otorgado.
 */
class AndroidReminderScheduler(private val context: Context) : ReminderScheduler {

    private val alarmManager: AlarmManager by lazy {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    override fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun schedule(task: TaskEntity) {
        val triggerAt = task.reminderTimeMillis
        if (!task.isReminderEnabled || task.isCompleted || triggerAt == null || task.id <= 0L) {
            cancel(task.id)
            return
        }

        val pendingIntent = buildPendingIntent(task.id)
        val safeTrigger = triggerAt.coerceAtLeast(System.currentTimeMillis() + 2_000L)

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent
            )
        }
    }

    override fun cancel(taskId: Long) {
        if (taskId <= 0L) return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
        }
        val existing = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
