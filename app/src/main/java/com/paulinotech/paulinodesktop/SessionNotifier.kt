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
    const val EXTRA_INDEX = "index"
    private const val CHANNEL = "session"
    private var channelMade = false

    fun show(context: Context, names: List<String>) {
        val manager = NotificationManagerCompat.from(context)
        if (!channelMade) {
            manager.createNotificationChannel(
                NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName("Desktop session")
                    .setDescription("Commands and workspaces while another window is focused")
                    .build()
            )
            channelMade = true
        }
        val open = activityIntent(context, "open")
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Paulino Desktop")
            .setContentText("Session is on. Tap to return.")
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(0, "Commands", broadcast(context, 1, Intent(context, SessionActionReceiver::class.java).setAction(COMMANDS)))
            .apply {
                names.take(3).forEachIndexed { index, name ->
                    val label = name.ifBlank { "Ctrl+${index + 1}" }
                    addAction(0, label, broadcast(context, 2 + index, Intent(context, SessionActionReceiver::class.java).setAction(WORKSPACE).putExtra(EXTRA_INDEX, index)))
                }
            }
            .build()
        try {
            manager.notify(41, notification)
        } catch (_: SecurityException) {
            // The user has not allowed notifications.
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(41)
    }

    private fun activityIntent(context: Context, kind: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("session", kind)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or immutable()
        return PendingIntent.getActivity(context, 10, intent, flags)
    }

    private fun broadcast(context: Context, request: Int, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or immutable())

    private fun immutable(): Int = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
}
