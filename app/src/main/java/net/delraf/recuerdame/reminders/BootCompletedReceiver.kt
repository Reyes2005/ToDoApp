package net.delraf.recuerdame.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.delraf.recuerdame.RecuerdaMeApplication

/**
 * Restaura automáticamente todas las alarmas de recordatorios activas
 * después de reiniciar el dispositivo o actualizar la aplicación.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as RecuerdaMeApplication
        val repository = app.repository
        val scheduler = AndroidReminderScheduler(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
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
                        scheduler.schedule(task.copy(reminderTimeMillis = normalized, isReminderEnabled = true))
                    } else {
                        repository.updateReminderSchedule(task.id, trigger, false)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
