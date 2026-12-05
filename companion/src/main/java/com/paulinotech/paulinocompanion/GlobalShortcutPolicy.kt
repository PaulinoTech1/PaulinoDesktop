package com.paulinotech.paulinocompanion

internal enum class GlobalDesktopAction(val sessionExtra: String, val label: String) {
    COMMAND_PALETTE("commands", "Command Palette (Ctrl+Space)"),
    APP_SWITCHER("switcher", "Switch Apps (Alt+Tab)"),
    FILES_WINDOW("files-window", "Files Window (Meta+E)"),
    NOTES_WINDOW("notes-window", "Notes Window (Meta+N)"),
    SHOW_DESKTOP("desktop", "Paulino Desktop (Meta+D)")
}

/**
 * Pure-Kotlin global hotkey classifier with debounce gating.
 * Uses Android KeyEvent keycode constants so unit tests run directly on the JVM.
 */
internal object GlobalShortcutPolicy {
    const val KEYCODE_SPACE = 62
    const val KEYCODE_TAB = 61
    const val KEYCODE_E = 33
    const val KEYCODE_N = 42
    const val KEYCODE_D = 32
    const val COOLDOWN_MS = 250L

    fun match(
        keyCode: Int,
        isCtrlPressed: Boolean,
        isAltPressed: Boolean,
        isMetaPressed: Boolean,
        isKeyDown: Boolean
    ): GlobalDesktopAction? {
        if (!isKeyDown) return null
        return when {
            isCtrlPressed && !isAltPressed && !isMetaPressed && keyCode == KEYCODE_SPACE ->
                GlobalDesktopAction.COMMAND_PALETTE
            isAltPressed && !isCtrlPressed && !isMetaPressed && keyCode == KEYCODE_TAB ->
                GlobalDesktopAction.APP_SWITCHER
            isMetaPressed && !isCtrlPressed && !isAltPressed && keyCode == KEYCODE_E ->
                GlobalDesktopAction.FILES_WINDOW
            isMetaPressed && !isCtrlPressed && !isAltPressed && keyCode == KEYCODE_N ->
                GlobalDesktopAction.NOTES_WINDOW
            isMetaPressed && !isCtrlPressed && !isAltPressed && keyCode == KEYCODE_D ->
                GlobalDesktopAction.SHOW_DESKTOP
            else -> null
        }
    }

    fun shouldTrigger(lastTriggeredMs: Long, nowMs: Long): Boolean =
        nowMs - lastTriggeredMs >= COOLDOWN_MS
}
