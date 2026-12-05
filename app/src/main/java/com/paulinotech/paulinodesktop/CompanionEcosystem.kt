package com.paulinotech.paulinodesktop

/**
 * Tracks optional secondary & companion apps that turn Paulino Desktop into a fuller laptop replacement
 * without bloating the core launcher or requiring privileged permissions.
 */
internal enum class CompanionCategory(val label: String) {
    COMPANION("Paulino Companion"),
    DESKTOP_BROWSER("Desktop browser"),
    OFFLINE_OFFICE("Offline office suite"),
    LINUX_TERMINAL("Linux / Terminal"),
    FILE_SYNC("Cloud & PC file sync")
}

internal data class CompanionRecommendation(
    val category: CompanionCategory,
    val title: String,
    val summary: String,
    val packageHints: List<String>
)

internal data class CompanionStatus(
    val recommendation: CompanionRecommendation,
    val installedPackage: String?
) {
    val installed: Boolean get() = installedPackage != null
}

internal object CompanionEcosystem {
    const val COMPANION_PACKAGE = "com.paulinotech.paulinocompanion"
    const val ACTION_OPEN_TOUCHPAD = "com.paulinotech.paulinocompanion.ACTION_OPEN_TOUCHPAD"
    const val EXTRA_TARGET_DISPLAY_ID = "com.paulinotech.paulinocompanion.EXTRA_TARGET_DISPLAY_ID"

    val recommendations: List<CompanionRecommendation> = listOf(
        CompanionRecommendation(
            category = CompanionCategory.COMPANION,
            title = "Paulino Companion (Touchpad & Global Hotkeys)",
            summary = "Turns your phone screen into a multi-touch trackpad for the monitor and adds optional global Ctrl+Space / Alt+Tab hotkeys and a quick edge dock.",
            packageHints = listOf(COMPANION_PACKAGE)
        ),
        CompanionRecommendation(
            category = CompanionCategory.DESKTOP_BROWSER,
            title = "Desktop-class Browser (Vivaldi / Firefox / Brave)",
            summary = "Pairs with Web Shortcuts so Google Docs, Sheets, Canva, and web IDEs run in full desktop mode with extensions.",
            packageHints = listOf(
                "com.vivaldi.browser",
                "org.mozilla.firefox",
                "com.brave.browser",
                "com.kiwibrowser.browser",
                "com.android.chrome"
            )
        ),
        CompanionRecommendation(
            category = CompanionCategory.OFFLINE_OFFICE,
            title = "Offline Office (Collabora / OnlyOffice)",
            summary = "Opens .docx, .xlsx, and .pptx files directly from Paulino Files without needing cloud storage.",
            packageHints = listOf(
                "com.collabora.libreoffice",
                "com.onlyoffice.documents",
                "com.microsoft.office.officehubrow"
            )
        ),
        CompanionRecommendation(
            category = CompanionCategory.LINUX_TERMINAL,
            title = "Linux & Terminal (Termux / Android Terminal)",
            summary = "Adds a real shell, SSH, Git, Python, and optional X11 Linux apps for developer workflows.",
            packageHints = listOf(
                "com.termux",
                "com.android.virtualization.terminal",
                "com.termux.x11"
            )
        ),
        CompanionRecommendation(
            category = CompanionCategory.FILE_SYNC,
            title = "File Sync & Remote Drives (Syncthing / Round Sync / KDE Connect)",
            summary = "Exposes PC folders, NAS shares, or cloud drives directly inside Paulino Files via Android's Storage Access Framework.",
            packageHints = listOf(
                "com.github.catfriend1.syncthingandroid",
                "com.nutomic.syncthingandroid",
                "ca.pkay.rcloneexplorer",
                "org.kde.kdeconnect_tp"
            )
        )
    )

    /** Matches installed package names against each companion category, preserving priority order. */
    fun evaluate(installedPackages: Set<String>): List<CompanionStatus> =
        recommendations.map { rec ->
            val found = rec.packageHints.firstOrNull { it in installedPackages }
            CompanionStatus(rec, found)
        }

    fun hasCompanionApp(installedPackages: Set<String>): Boolean =
        COMPANION_PACKAGE in installedPackages
}
