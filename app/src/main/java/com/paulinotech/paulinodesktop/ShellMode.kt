package com.paulinotech.paulinodesktop

internal object ShellMode {
    fun showDesktop(wide: Boolean, overviewOpen: Boolean, query: String): Boolean =
        wide && !overviewOpen && query.isEmpty()

    fun shortcutLabel(profileId: String, slots: List<String?>, profiles: List<WorkspaceProfile>): String? {
        val keys = (0..2).mapNotNull { index ->
            if (ShortcutSlots.resolve(slots, profiles, index)?.id == profileId) "Ctrl+${index + 1}" else null
        }
        return keys.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    /**
     * The tip under the clock. On the monitor, apps open full screen over the desktop (Android decides that), so the tip
     * says how to come back. Back sends an app to the background, which shows the desktop underneath again. Esc is not
     * mentioned: it goes to the focused app, and Calculator ignored it in testing.
     */
    fun desktopTip(onMonitor: Boolean): String =
        if (onMonitor) "Apps open full screen on the monitor. Press Back in an app to return here. Ctrl+Space opens commands."
        else "The taskbar holds pinned apps. Pin is on each icon in Apps. Ctrl+Space opens commands."

    fun taskbarRecent(pinned: List<String>, recent: List<String>): List<String> {
        val pins = pinned.toSet()
        return recent.filter { it !in pins }.distinct()
    }
}
