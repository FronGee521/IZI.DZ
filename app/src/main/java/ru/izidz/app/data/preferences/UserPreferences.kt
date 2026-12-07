package ru.izidz.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

 data class AppPreferences(
    val theme: String = "system",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 18,
    val reminderMinute: Int = 0
)

@Singleton
class UserPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
    }

    val flow: Flow<AppPreferences> = dataStore.data.map { prefs ->
        AppPreferences(
            theme = prefs[Keys.theme] ?: "system",
            reminderEnabled = prefs[Keys.reminderEnabled] ?: false,
            reminderHour = prefs[Keys.reminderHour] ?: 18,
            reminderMinute = prefs[Keys.reminderMinute] ?: 0
        )
    }

    suspend fun setTheme(value: String) {
        dataStore.edit { it[Keys.theme] = value }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.reminderEnabled] = enabled
            it[Keys.reminderHour] = hour
            it[Keys.reminderMinute] = minute
        }
    }
}
