package com.focustimer.app.data.model

data class TimerState(
    val mode: TimerMode = TimerMode.FOCUS,
    val totalSeconds: Int = TimerMode.FOCUS.defaultDurationMinutes * 60,
    val remainingSeconds: Int = TimerMode.FOCUS.defaultDurationMinutes * 60,
    val isRunning: Boolean = false,
    val completedSessions: Int = 0,
    val sessionsUntilLongBreak: Int = 4
) {
    val progress: Float
        get() = if (totalSeconds == 0) 0f else remainingSeconds.toFloat() / totalSeconds.toFloat()

    val formattedTime: String
        get() {
            val minutes = remainingSeconds / 60
            val seconds = remainingSeconds % 60
            return "%02d:%02d".format(minutes, seconds)
        }
}
