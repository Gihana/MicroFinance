package com.focustimer.app.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.focustimer.app.MainActivity
import com.focustimer.app.R
import com.focustimer.app.data.model.TimerMode

object NotificationHelper {

    const val ONGOING_CHANNEL_ID = "focus_timer_ongoing"
    const val COMPLETE_CHANNEL_ID = "focus_timer_complete"
    const val FOREGROUND_NOTIFICATION_ID = 1
    const val COMPLETION_NOTIFICATION_ID = 2

    const val ACTION_STOP = "com.focustimer.app.ACTION_STOP"

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val ongoingChannel = NotificationChannel(
            ONGOING_CHANNEL_ID,
            "Timer Running",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the current timer countdown"
            setShowBadge(false)
        }

        val completeChannel = NotificationChannel(
            COMPLETE_CHANNEL_ID,
            "Timer Complete",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a timer phase finishes"
            enableVibration(true)
        }

        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(completeChannel)
    }

    fun buildForegroundNotification(
        context: Context,
        mode: TimerMode,
        formattedTime: String
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(ACTION_STOP).setPackage(context.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, ONGOING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(mode.displayName)
            .setContentText(formattedTime)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .build()
    }

    fun showCompletionNotification(context: Context, completedMode: TimerMode) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openIntent = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = when (completedMode) {
            TimerMode.FOCUS -> "Focus session complete!"
            TimerMode.SHORT_BREAK -> "Short break over — time to focus!"
            TimerMode.LONG_BREAK -> "Long break over — ready to focus!"
        }
        val text = when (completedMode) {
            TimerMode.FOCUS -> "Great work. Take a break."
            else -> "Let's get back to it."
        }

        val notification = NotificationCompat.Builder(context, COMPLETE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        manager.notify(COMPLETION_NOTIFICATION_ID, notification)
    }
}
