package net.delraf.recuerdame.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.delraf.recuerdame.RecuerdaMeApplication
import net.delraf.recuerdame.data.local.RecurrenceType

/**
 * Receptor de alarmas de recordatorio y acciones rápidas desde la notificación.
 * Si la tarea es periódica, calcula y programa automáticamente la siguiente ocurrencia.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as RecuerdaMeApplication
        val repository = app.repository
        val scheduler = AndroidReminderScheduler(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_COMPLETE_TASK -> {
                        val task = repository.getTaskById(taskId)
                        if (task != null && !task.isCompleted) {
                            repository.toggleTaskCompletion(task)
                        }
                        repository.updateReminderSchedule(
                            taskId = taskId,
                            reminderTimeMillis = null,
                            isEnabled = false
                        )
                        scheduler.cancel(taskId)
                        ReminderNotificationHelper.cancelNotification(context, taskId)
                    }

                    ACTION_TRIGGER_REMINDER, null -> {
                        val task = repository.getTaskById(taskId) ?: return@launch
                        if (task.isCompleted || !task.isReminderEnabled) {
                            scheduler.cancel(taskId)
                            return@launch
                        }

                        ReminderNotificationHelper.showReminderNotification(context, task)

                        val baseTime = task.reminderTimeMillis ?: System.currentTimeMillis()
                        if (task.recurrence != RecurrenceType.NONE) {
                            val nextTrigger = RecurrenceCalculator.calculateNextTrigger(
                                baseTriggerMillis = baseTime,
                                type = task.recurrence,
                                interval = task.recurrenceInterval
                            )
                            if (nextTrigger != null) {
                                repository.updateReminderSchedule(
                                    taskId = task.id,
                                    reminderTimeMillis = nextTrigger,
                                    isEnabled = true
                                )
                                scheduler.schedule(
                                    task.copy(
                                        reminderTimeMillis = nextTrigger,
                                        isReminderEnabled = true
                                    )
                                )
                            }
                        } else {
                            repository.updateReminderSchedule(
                                taskId = task.id,
                                reminderTimeMillis = task.reminderTimeMillis,
                                isEnabled = false
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "net.delraf.recuerdame.ACTION_TRIGGER_REMINDER"
        const val ACTION_COMPLETE_TASK = "net.delraf.recuerdame.ACTION_COMPLETE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
