package com.paulinotech.paulinodesktop

import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class PostedNote(val key: String, val app: String, val title: String, val body: String)

internal object PostedNotes {
    var current by mutableStateOf<List<PostedNote>>(emptyList())
        private set
    private val opens = mutableMapOf<String, PendingIntent?>()

    fun replace(items: List<Pair<PostedNote, PendingIntent?>>) {
        opens.clear()
        items.forEach { opens[it.first.key] = it.second }
        val notes = items.map { it.first }
        if (notes != current) current = notes
    }

    fun open(key: String) {
        try {
            opens[key]?.send()
        } catch (_: PendingIntent.CanceledException) {
            // The notification is already gone.
        }
    }
}

class DesktopNotificationListener : NotificationListenerService() {
    private val main = Handler(Looper.getMainLooper())

    override fun onListenerConnected() = publish()
    override fun onNotificationPosted(sbn: StatusBarNotification) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = publish()

    private fun publish() {
        val items = try {
            activeNotifications
                .filter { it.packageName != packageName }
                .sortedByDescending { it.postTime }
                .take(6)
                .map { note ->
                    val extras = note.notification.extras
                    val title = extras?.getCharSequence("android.title")?.toString().orEmpty()
                    val body = extras?.getCharSequence("android.text")?.toString().orEmpty()
                    val label = try {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(note.packageName, 0)).toString()
                    } catch (_: Exception) {
                        note.packageName
                    }
                    PostedNote(note.key, label, title.ifBlank { label }, body) to note.notification.contentIntent
                }
        } catch (_: SecurityException) {
            emptyList()
        }
        main.post { PostedNotes.replace(items) }
    }
}
