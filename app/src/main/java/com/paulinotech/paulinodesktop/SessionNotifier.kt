package com.paulinotech.paulinodesktop

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

internal object SessionActions {
    const val COMMANDS = "com.paulinotech.paulinodesktop.SESSION_COMMANDS"
    const val WORKSPACE = "com.paulinotech.paulinodesktop.SESSION_WORKSPACE"
    const val FILES = "com.paulinotech.paulinodesktop.SESSION_FILES"
    const val NOTES = "com.paulinotech.paulinodesktop.SESSION_NOTES"
    const val EXTRA_INDEX = "index"
    private const val CHANNEL = "session"
    private var channelMade = false

    fun show(context: Context, names: List<String>) {
        val manager = NotificationManagerCompat.from(context)
        if (!channelMade) {
            manager.createNotificationChannel(
                NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName("Desktop session")
                    .setDescription("Commands, Files, and Notes while another window is focused")
                    .build()
            )
            channelMade = true
        }
        val open = activityIntent(context, "open")
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Paulino Desktop")
            .setContentText("Session is on. Tap to return to desktop.")
            .setOngoing(true)
            .setContentIntent(open)
            // Actions open the desktop directly. Android 12+ blocks activity starts from a receiver tapped in a notification.
            .addAction(0, "Commands", activityIntent(context, "commands", request = 11))
            .addAction(0, "Files", activityIntent(context, "files", request = 15))
            .addAction(0, "Notes", activityIntent(context, "notes", request = 16))
            .build()
        try {
            manager.notify(41, notification)
        } catch (_: SecurityException) {
            // The user has not allowed notifications.
        }
    }

    /** True when Android will hide the session notification: notifications are off for the app, or the user turned this channel off. */
    fun blocked(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        return SessionNotice.blocked(manager.areNotificationsEnabled(), manager.getNotificationChannelCompat(CHANNEL)?.importance)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(41)
    }

    private fun activityIntent(context: Context, kind: String, request: Int = 10, extras: Intent.() -> Unit = {}): PendingIntent {
        val intent = Intent(context, SessionEntryActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("session", kind)
            .apply(extras)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or immutable()
        return PendingIntent.getActivity(context, request, intent, flags)
    }

    private fun immutable(): Int = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
}
