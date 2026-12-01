package net.delraf.recuerdame

import android.app.Application
import net.delraf.recuerdame.data.local.DataStoreSettingsRepository
import net.delraf.recuerdame.data.local.RecuerdaMeDatabase
import net.delraf.recuerdame.data.local.RoomTaskRepository
import net.delraf.recuerdame.data.local.SettingsRepository
import net.delraf.recuerdame.data.local.TaskRepository
import net.delraf.recuerdame.data.remote.AndroidNetworkChecker
import net.delraf.recuerdame.data.remote.DelrafApiClient
import net.delraf.recuerdame.data.remote.UpdateRepository
import net.delraf.recuerdame.reminders.AndroidReminderScheduler
import net.delraf.recuerdame.reminders.ReminderNotificationHelper
import net.delraf.recuerdame.reminders.ReminderScheduler

/**
 * Contenedor de dependencias a nivel de aplicación para RecuerdaME.
 */
class RecuerdaMeApplication : Application() {

    val database: RecuerdaMeDatabase by lazy {
        RecuerdaMeDatabase.getInstance(this)
    }

    val repository: TaskRepository by lazy {
        RoomTaskRepository(database.taskDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(this)
    }

    val reminderScheduler: ReminderScheduler by lazy {
        AndroidReminderScheduler(this)
    }

    val apiClient: DelrafApiClient by lazy {
        DelrafApiClient(
            networkChecker = AndroidNetworkChecker(this)
        )
    }

    val updateRepository: UpdateRepository by lazy {
        UpdateRepository(apiClient = apiClient)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.ensureChannel(this)
    }
}
