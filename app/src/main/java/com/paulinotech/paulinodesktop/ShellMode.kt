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

    fun taskbarRecent(pinned: List<String>, recent: List<String>): List<String> {
        val pins = pinned.toSet()
        return recent.filter { it !in pins }.distinct()
    }
}
