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

    /** Shown on the phone catalog and the desktop until setup is finished. */
    fun setupCardDetail(onMonitor: Boolean): String =
        if (onMonitor) "Connect a keyboard, or add starter web apps."
        else "No monitor connected. Pair a keyboard, turn on screen mirroring for a TV, or add starter web apps."

    fun taskbarRecent(pinned: List<String>, recent: List<String>): List<String> {
        val pins = pinned.toSet()
        return recent.filter { it !in pins }.distinct()
    }

    /** The dock hint is only for the wide taskbar. On a narrow screen the app list already has Pin, and the hint crowds icons. */
    fun showDockPinHint(pinnedEmpty: Boolean, compact: Boolean): Boolean = pinnedEmpty && !compact

    fun dockPinHint(): String = "Pin apps from Apps"

    fun emptyDockTip(): String = "Open Apps and pin the ones you want on the taskbar."

    const val FOLDER_VISIBLE = 12

    /** Shown under the visible file names when the chosen folder has more than we list on the desktop. */
    fun folderOverflow(visible: Int, listed: Int, truncated: Boolean): String? {
        val hidden = (listed - visible).coerceAtLeast(0)
        return when {
            truncated && hidden > 0 -> "$hidden more listed, and the folder may still have more. Open the folder to see the rest."
            truncated -> "The folder may have more files. Open the folder to see the rest."
            hidden > 0 -> "$hidden more in this folder. Open the folder to see the rest."
            else -> null
        }
    }

    /** Shortcuts handled while MainActivity is focused. */
    fun keyboardShortcutLines(): List<Pair<String, String>> = listOf(
        "Ctrl+Space" to "Commands, files, web apps, calculator, and unit converter",
        "Ctrl+E" to "Open Files browser",
        "Ctrl+N" to "Open Notes scratchpad",
        "Ctrl+Shift+V" to "Clipboard & pinned snippets",
        "Ctrl+F" to "Search applications",
        "Ctrl+," to "Open Settings",
        "F1 or Ctrl+/" to "Offline help & keyboard shortcuts",
        "Ctrl+Shift+W" to "Workspaces",
        "Ctrl+1, Ctrl+2, or Ctrl+3" to "Open the assigned workspace",
        "Ctrl+Tab" to "Switch to an app opened this session. Hold Ctrl, press Tab to move, release to switch",
        "Esc" to "Close Commands, a menu, or Apps, or clear search",
        "Shift+F10" to "App menu (including Left/Right window snap on a monitor)",
        "Shift+Enter" to "Open the selected application full screen",
        "Arrow keys or Enter" to "Open Apps from the desktop, or move the selection in Apps"
    )
}
