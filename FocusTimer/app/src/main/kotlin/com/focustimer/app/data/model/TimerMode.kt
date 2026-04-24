package com.focustimer.app.data.model

enum class TimerMode(
    val displayName: String,
    val defaultDurationMinutes: Int
) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}
