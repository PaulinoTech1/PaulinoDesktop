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

/** Main-thread only. While the app is not visible the list is not updated. It is read once when the app becomes visible. */
internal object PostedNotes {
    var current by mutableStateOf<List<PostedNote>>(emptyList())
        private set
    private val opens = mutableMapOf<String, PendingIntent?>()
    private var stale = true
    private var refresher: (() -> Unit)? = null

    fun attach(refresh: () -> Unit) {
        refresher = refresh
    }

    fun detach() {
        refresher = null
    }

    fun markStale() {
        stale = true
    }

    fun refreshIfStale() {
        if (stale) refresher?.invoke()
    }

    fun replace(items: List<Pair<PostedNote, PendingIntent?>>) {
        stale = false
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
    private val labels = LabelCache(64) { packageName ->
        try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
        } catch (_: Exception) {
            packageName
        }
    }
    private val debounce = Debouncer(
        delayMs = 250L,
        schedule = { delay, task -> main.postDelayed(task, delay) },
        unschedule = { task -> main.removeCallbacks(task) }
    )

    override fun onListenerConnected() {
        PostedNotes.attach(::refreshNow)
        request()
    }

    override fun onListenerDisconnected() {
        debounce.cancel()
        PostedNotes.detach()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = request()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = request()

    override fun onDestroy() {
        debounce.cancel()
        PostedNotes.detach()
        super.onDestroy()
    }

    /** Bursts collapse into one read, and nothing is read while the app is not visible. */
    private fun request() {
        if (!AppVisibility.started) {
            PostedNotes.markStale()
            return
        }
        debounce.trigger { publish() }
    }

    private fun refreshNow() {
        debounce.cancel()
        labels.clear()
        publish()
    }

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
                    val label = labels.get(note.packageName)
                    PostedNote(note.key, label, title.ifBlank { label }, body) to note.notification.contentIntent
                }
        } catch (_: SecurityException) {
            emptyList()
        }
        PostedNotes.replace(items)
    }
}