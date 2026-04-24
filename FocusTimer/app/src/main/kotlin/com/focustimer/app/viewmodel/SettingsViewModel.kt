package com.focustimer.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focustimer.app.data.preferences.UserPreferences
import com.focustimer.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserPreferencesRepository(application)

    val userPreferences: StateFlow<UserPreferences> = repository.userPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun updateFocusDuration(minutes: Int) = viewModelScope.launch {
        repository.updateFocusDuration(minutes)
    }

    fun updateShortBreakDuration(minutes: Int) = viewModelScope.launch {
        repository.updateShortBreakDuration(minutes)
    }

    fun updateLongBreakDuration(minutes: Int) = viewModelScope.launch {
        repository.updateLongBreakDuration(minutes)
    }

    fun updateSessionsUntilLongBreak(count: Int) = viewModelScope.launch {
        repository.updateSessionsUntilLongBreak(count)
    }

    fun resetSessions() = viewModelScope.launch {
        repository.resetSessions()
    }
}
