package com.focustimer.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

data class UserPreferences(
    val focusDurationMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val completedSessions: Int = 0,
    val sessionsUntilLongBreak: Int = 4
)

class UserPreferencesRepository(private val context: Context) {

    companion object {
        val FOCUS_DURATION = intPreferencesKey("focus_duration_minutes")
        val SHORT_BREAK_DURATION = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_DURATION = intPreferencesKey("long_break_minutes")
        val COMPLETED_SESSIONS = intPreferencesKey("completed_sessions")
        val SESSIONS_UNTIL_LONG_BREAK = intPreferencesKey("sessions_until_long_break")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            focusDurationMinutes = prefs[FOCUS_DURATION] ?: 25,
            shortBreakMinutes = prefs[SHORT_BREAK_DURATION] ?: 5,
            longBreakMinutes = prefs[LONG_BREAK_DURATION] ?: 15,
            completedSessions = prefs[COMPLETED_SESSIONS] ?: 0,
            sessionsUntilLongBreak = prefs[SESSIONS_UNTIL_LONG_BREAK] ?: 4
        )
    }

    suspend fun updateFocusDuration(minutes: Int) {
        context.dataStore.edit { it[FOCUS_DURATION] = minutes }
    }

    suspend fun updateShortBreakDuration(minutes: Int) {
        context.dataStore.edit { it[SHORT_BREAK_DURATION] = minutes }
    }

    suspend fun updateLongBreakDuration(minutes: Int) {
        context.dataStore.edit { it[LONG_BREAK_DURATION] = minutes }
    }

    suspend fun updateSessionsUntilLongBreak(count: Int) {
        context.dataStore.edit { it[SESSIONS_UNTIL_LONG_BREAK] = count }
    }

    suspend fun incrementCompletedSessions() {
        context.dataStore.edit { prefs ->
            val current = prefs[COMPLETED_SESSIONS] ?: 0
            prefs[COMPLETED_SESSIONS] = current + 1
        }
    }

    suspend fun resetSessions() {
        context.dataStore.edit { it[COMPLETED_SESSIONS] = 0 }
    }
}
