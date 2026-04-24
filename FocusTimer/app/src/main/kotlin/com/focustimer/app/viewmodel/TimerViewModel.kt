package com.focustimer.app.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focustimer.app.data.model.TimerState
import com.focustimer.app.data.preferences.UserPreferencesRepository
import com.focustimer.app.service.TimerService
import com.focustimer.app.service.TimerServiceConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepository = UserPreferencesRepository(application)
    private val serviceConnection = TimerServiceConnection()
    private var isBound = false

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    init {
        viewModelScope.launch {
            serviceConnection.service.collect { service ->
                if (service != null) {
                    service.timerState.collect { state ->
                        _timerState.value = state
                    }
                }
            }
        }
    }

    fun bindService() {
        if (isBound) return
        val context = getApplication<Application>()
        val intent = Intent(context, TimerService::class.java)
        context.startForegroundService(intent)
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        isBound = true
    }

    fun unbindService() {
        if (!isBound) return
        val context = getApplication<Application>()
        context.unbindService(serviceConnection)
        isBound = false
    }

    fun startTimer() {
        serviceConnection.service.value?.startTimer()
    }

    fun pauseTimer() {
        serviceConnection.service.value?.pauseTimer()
    }

    fun resetTimer() {
        serviceConnection.service.value?.resetTimer()
    }

    fun skipMode() {
        serviceConnection.service.value?.skipToNextMode()
    }

    override fun onCleared() {
        unbindService()
        super.onCleared()
    }
}
