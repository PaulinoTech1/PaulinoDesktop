package com.paulinotech.paulinodesktop

/** Pure checklist state for the "Turn your phone into a laptop" Setup Guide. */
data class LaptopSetupStatus(
    val hardwareKeyboard: Boolean,
    val onMonitor: Boolean,
    val screenMirroring: Boolean,
    val hasFolder: Boolean,
    val webShortcutCount: Int,
    val populatedWorkspaceCount: Int
) {
    val displayReady: Boolean get() = onMonitor || screenMirroring
    val webReady: Boolean get() = webShortcutCount > 0
    val workspacesReady: Boolean get() = populatedWorkspaceCount > 0

    val completedSteps: Int
        get() = listOf(hardwareKeyboard, displayReady, hasFolder, webReady, workspacesReady).count { it }

    val totalSteps: Int get() = 5

    val allDone: Boolean get() = completedSteps == totalSteps

    fun progressLabel(): String = "$completedSteps of $totalSteps ready"

    fun displayHeadline(): String = when {
        onMonitor -> "External monitor connected"
        screenMirroring -> "Screen mirroring mode is on"
        else -> "Using phone screen (connect a TV/monitor or turn on Mirroring)"
    }
}
