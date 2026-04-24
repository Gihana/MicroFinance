package com.focustimer.app.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Binder
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import com.focustimer.app.data.model.TimerMode
import com.focustimer.app.data.model.TimerState
import com.focustimer.app.data.preferences.UserPreferences
import com.focustimer.app.data.preferences.UserPreferencesRepository
import com.focustimer.app.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TimerService : Service() {

    inner class TimerBinder : Binder() {
        fun getService(): TimerService = this@TimerService
    }

    private val binder = TimerBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var countDownTimer: CountDownTimer? = null
    private lateinit var prefsRepository: UserPreferencesRepository
    private var userPrefs = UserPreferences()

    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == NotificationHelper.ACTION_STOP) {
                pauseTimer()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefsRepository = UserPreferencesRepository(applicationContext)

        serviceScope.launch {
            prefsRepository.userPreferences.collect { prefs ->
                userPrefs = prefs
                // Sync session count from DataStore into state (without resetting timer)
                _timerState.update { it.copy(completedSessions = prefs.completedSessions) }
                // If not running, update durations to reflect new settings
                if (!_timerState.value.isRunning) {
                    val newTotal = durationForMode(_timerState.value.mode, prefs) * 60
                    _timerState.update { state ->
                        state.copy(
                            totalSeconds = newTotal,
                            remainingSeconds = newTotal,
                            sessionsUntilLongBreak = prefs.sessionsUntilLongBreak
                        )
                    }
                }
            }
        }

        val filter = IntentFilter(NotificationHelper.ACTION_STOP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stopReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(stopReceiver, filter)
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val state = _timerState.value
        startForeground(
            NotificationHelper.FOREGROUND_NOTIFICATION_ID,
            NotificationHelper.buildForegroundNotification(this, state.mode, state.formattedTime)
        )
        return START_STICKY
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        serviceScope.cancel()
        unregisterReceiver(stopReceiver)
        super.onDestroy()
    }

    fun startTimer() {
        if (_timerState.value.isRunning) return
        val remainingMs = _timerState.value.remainingSeconds * 1000L

        countDownTimer = object : CountDownTimer(remainingMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secs = (millisUntilFinished / 1000).toInt()
                _timerState.update { it.copy(remainingSeconds = secs, isRunning = true) }
                updateForegroundNotification()
            }

            override fun onFinish() {
                _timerState.update { it.copy(remainingSeconds = 0, isRunning = false) }
                onTimerFinished()
            }
        }.start()

        _timerState.update { it.copy(isRunning = true) }
        updateForegroundNotification()
    }

    fun pauseTimer() {
        countDownTimer?.cancel()
        countDownTimer = null
        _timerState.update { it.copy(isRunning = false) }
        updateForegroundNotification()
    }

    fun resetTimer() {
        countDownTimer?.cancel()
        countDownTimer = null
        val totalSeconds = durationForMode(_timerState.value.mode, userPrefs) * 60
        _timerState.update {
            it.copy(
                remainingSeconds = totalSeconds,
                totalSeconds = totalSeconds,
                isRunning = false
            )
        }
        updateForegroundNotification()
    }

    fun skipToNextMode() {
        countDownTimer?.cancel()
        countDownTimer = null
        val currentState = _timerState.value
        val nextMode = nextMode(currentState.mode, currentState.completedSessions, currentState.sessionsUntilLongBreak)
        val totalSeconds = durationForMode(nextMode, userPrefs) * 60
        _timerState.update {
            it.copy(
                mode = nextMode,
                totalSeconds = totalSeconds,
                remainingSeconds = totalSeconds,
                isRunning = false
            )
        }
        updateForegroundNotification()
    }

    private fun onTimerFinished() {
        val state = _timerState.value
        val completedMode = state.mode

        NotificationHelper.showCompletionNotification(this, completedMode)

        var newCompletedSessions = state.completedSessions
        if (completedMode == TimerMode.FOCUS) {
            newCompletedSessions++
            serviceScope.launch { prefsRepository.incrementCompletedSessions() }
        }

        val nextMode = nextMode(completedMode, newCompletedSessions, state.sessionsUntilLongBreak)
        val totalSeconds = durationForMode(nextMode, userPrefs) * 60

        _timerState.update {
            it.copy(
                mode = nextMode,
                totalSeconds = totalSeconds,
                remainingSeconds = totalSeconds,
                isRunning = false,
                completedSessions = newCompletedSessions
            )
        }
        updateForegroundNotification()
    }

    private fun nextMode(current: TimerMode, completedSessions: Int, sessionsUntilLongBreak: Int): TimerMode {
        return when (current) {
            TimerMode.FOCUS -> {
                if (completedSessions % sessionsUntilLongBreak == 0) TimerMode.LONG_BREAK
                else TimerMode.SHORT_BREAK
            }
            else -> TimerMode.FOCUS
        }
    }

    private fun durationForMode(mode: TimerMode, prefs: UserPreferences): Int {
        return when (mode) {
            TimerMode.FOCUS -> prefs.focusDurationMinutes
            TimerMode.SHORT_BREAK -> prefs.shortBreakMinutes
            TimerMode.LONG_BREAK -> prefs.longBreakMinutes
        }
    }

    private fun updateForegroundNotification() {
        val state = _timerState.value
        val notification = NotificationHelper.buildForegroundNotification(
            this, state.mode, state.formattedTime
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NotificationHelper.FOREGROUND_NOTIFICATION_ID, notification)
    }
}
