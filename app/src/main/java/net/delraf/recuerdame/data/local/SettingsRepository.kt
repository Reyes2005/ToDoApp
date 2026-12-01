package net.delraf.recuerdame.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.delraf.recuerdame.data.remote.MotdDisplayMode

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "recuerdame_settings"
)

enum class ThemeMode(val label: String) {
    SYSTEM("Seguir sistema"),
    LIGHT("Claro"),
    DARK("Oscuro");

    companion object {
        fun fromStored(raw: String?): ThemeMode {
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val checkUpdatesOnLaunch: Boolean = true,
    val motdDisplayMode: MotdDisplayMode = MotdDisplayMode.ON_UPDATE,
    val lastSeenMotdId: String? = null,
    val lastSeenMotdUpdatedAt: String? = null,
    val lastUpdateCheckMillis: Long? = null,
    val lastBackupMillis: Long? = null
)

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setCheckUpdatesOnLaunch(enabled: Boolean)
    suspend fun setMotdDisplayMode(mode: MotdDisplayMode)
    suspend fun markMotdSeen(id: String, updatedAt: String)
    suspend fun updateLastUpdateCheck(timestampMillis: Long)
    suspend fun updateLastBackupTimestamp(timestampMillis: Long)
}

/**
 * Repositorio de preferencias de usuario respaldado por Jetpack DataStore.
 */
class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CHECK_UPDATES_ON_LAUNCH = booleanPreferencesKey("check_updates_on_launch")
        val MOTD_DISPLAY_MODE = stringPreferencesKey("motd_display_mode")
        val LAST_SEEN_MOTD_ID = stringPreferencesKey("last_seen_motd_id")
        val LAST_SEEN_MOTD_UPDATED_AT = stringPreferencesKey("last_seen_motd_updated_at")
        val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
    }

    override val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            checkUpdatesOnLaunch = prefs[Keys.CHECK_UPDATES_ON_LAUNCH] ?: true,
            motdDisplayMode = MotdDisplayMode.fromStored(prefs[Keys.MOTD_DISPLAY_MODE]),
            lastSeenMotdId = prefs[Keys.LAST_SEEN_MOTD_ID],
            lastSeenMotdUpdatedAt = prefs[Keys.LAST_SEEN_MOTD_UPDATED_AT],
            lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MILLIS],
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS]
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setCheckUpdatesOnLaunch(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CHECK_UPDATES_ON_LAUNCH] = enabled }
    }

    override suspend fun setMotdDisplayMode(mode: MotdDisplayMode) {
        context.settingsDataStore.edit { it[Keys.MOTD_DISPLAY_MODE] = mode.name }
    }

    override suspend fun markMotdSeen(id: String, updatedAt: String) {
        context.settingsDataStore.edit {
            it[Keys.LAST_SEEN_MOTD_ID] = id
            it[Keys.LAST_SEEN_MOTD_UPDATED_AT] = updatedAt
        }
    }

    override suspend fun updateLastUpdateCheck(timestampMillis: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MILLIS] = timestampMillis }
    }

    override suspend fun updateLastBackupTimestamp(timestampMillis: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = timestampMillis }
    }
}
