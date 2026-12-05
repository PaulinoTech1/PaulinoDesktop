package com.paulinotech.paulinodesktop

import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class PostedNote(val key: String, val app: String, val title: String, val body: String, val clearable: Boolean = false)

/** Main-thread only. While the app is not visible the list is not updated. It is read once when the app becomes visible. */
internal object PostedNotes {
    var current by mutableStateOf<List<PostedNote>>(emptyList())
        private set
    private val opens = mutableMapOf<String, PendingIntent?>()
    private var stale = true
    private var refresher: (() -> Unit)? = null
    private var dismisser: ((String) -> Unit)? = null

    /** True only while Android has the listener connected, which is only after the user allowed notification access. */
    val canDismiss: Boolean get() = dismisser != null

    fun attach(refresh: () -> Unit, dismiss: (String) -> Unit) {
        refresher = refresh
        dismisser = dismiss
    }

    fun detach() {
        refresher = null
        dismisser = null
    }

    fun dismiss(key: String) {
        dismisser?.invoke(key)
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
        PostedNotes.attach(::refreshNow, ::dismiss)
        request()
    }

    /** Uses the connection Android already gave this listener; Android then reports the removal like any other. */
    private fun dismiss(key: String) {
        try {
            cancelNotification(key)
        } catch (_: RuntimeException) {
            // The listener was disconnected or the notification is already gone.
        }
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
                    val rawTitle = extras?.getCharSequence("android.title")?.toString().orEmpty()
                    val rawBody = extras?.getCharSequence("android.text")?.toString().orEmpty()
                    val label = labels.get(note.packageName)
                    val (title, body) = NotificationPreview.visible(label, rawTitle, rawBody, note.notification.visibility)
                    PostedNote(note.key, label, title, body, note.isClearable) to note.notification.contentIntent
                }
        } catch (_: SecurityException) {
            emptyList()
        }
        PostedNotes.replace(items)
    }
}