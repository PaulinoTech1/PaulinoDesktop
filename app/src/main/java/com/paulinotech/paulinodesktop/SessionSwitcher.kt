package com.paulinotech.paulinodesktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Apps this desktop opened since its process started, most recent first.
 *
 * This is not a list of running apps. Android gives a launcher no public way to see other apps' tasks
 * (getAppTasks is own-app only; getRunningTasks and getRecentTasks return only the caller's tasks), so the list
 * is written only at the moment PD starts an app and is never polled. Android may have closed some of these apps;
 * switching to one goes through LauncherApps.startMainActivity, which adds NEW_TASK and RESET_TASK_IF_NEEDED, so an
 * existing task comes to the front and a closed one starts again. Nothing is saved to disk.
 */
internal object SessionSwitcher {
    const val LIMIT = 8

    fun record(order: List<String>, key: String): List<String> =
        (listOf(key) + order.filter { it != key }).take(LIMIT)

    fun forget(order: List<String>, key: String): List<String> = order.filter { it != key }

    /** Keeps the recorded order and drops apps that are no longer installed or launchable. */
    fun available(order: List<String>, launchable: Set<String>): List<String> = order.filter { it in launchable }

    /**
     * PD is in front while the switcher is open, so no app is "current". The first press therefore selects the app
     * left most recently (index 0), which makes one Ctrl+Tab a quick way back to it. Shift selects the oldest.
     */
    fun firstIndex(size: Int, backward: Boolean): Int = when {
        size <= 0 -> -1
        backward -> size - 1
        else -> 0
    }

    fun step(index: Int, size: Int, backward: Boolean): Int {
        if (size <= 0) return -1
        val start = index.coerceIn(0, size - 1)
        return if (backward) (start - 1 + size) % size else (start + 1) % size
    }

    const val TITLE = "Switch apps"
    const val NOTE = "Opened from this desktop this session. Android may have closed some; switching reopens them."
    const val EMPTY = "No apps opened from this desktop yet. Open one from the taskbar or Apps first."
    const val KEY_HINT = "Hold Ctrl and press Tab to move, release Ctrl to switch. Esc cancels."

    fun tileDescription(label: String, selected: Boolean): String =
        "Switch to $label. Opened this session." + if (selected) " Selected." else ""
}

/** Process-wide so the list survives activity recreation (display moves, theme changes) but not PD's process. */
internal object SessionApps {
    var keys by mutableStateOf<List<String>>(emptyList())
        private set

    fun record(key: String) { keys = SessionSwitcher.record(keys, key) }

    fun forget(key: String) { keys = SessionSwitcher.forget(keys, key) }
}
