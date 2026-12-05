package com.paulinotech.paulinodesktop

import java.util.Locale

internal data class AppCandidate(val key: String, val label: String, val packageName: String)

data class WorkspaceTemplate(
    val id: String,
    val name: String,
    val summary: String,
    val slots: List<List<String>>
)

/**
 * Everyday laptop workspace templates that auto-fill with matching installed apps on any Android phone.
 * Hardware- and vendor-agnostic: matches generic app names and common package hints across all brands.
 */
internal object WorkspaceTemplates {
    private val browsers = listOf("chrome", "firefox", "brave", "edge", "browser", "duckduckgo", "opera", "vivaldi", "samsung internet", "sbrowser")
    private val docsOrNotes = listOf("docs", "word", "writer", "collabora", "onlyoffice", "keep", "notes", "obsidian", "notion", "evernote", "onenote", "jorte")
    private val calculators = listOf("calculator", "calc")
    private val mailApps = listOf("gmail", "outlook", "mail", "proton", "thunderbird", "k9", "fastmail")
    private val filesApps = listOf("files", "my files", "document", "solid explorer", "cx file", "file manager")
    private val calendarApps = listOf("calendar", "agenda")
    private val messagingApps = listOf("messages", "whatsapp", "signal", "telegram", "slack", "discord", "teams")
    private val terminalApps = listOf("termux", "terminal", "linux", "ssh", "juicessh", "connectbot", "acode", "code")

    val all = listOf(
        WorkspaceTemplate(
            id = "study",
            name = "Study",
            summary = "Browser, Docs/Notes, and Calculator",
            slots = listOf(browsers, docsOrNotes, calculators)
        ),
        WorkspaceTemplate(
            id = "writing",
            name = "Writing",
            summary = "Docs/Notes, Browser, and Files",
            slots = listOf(docsOrNotes, browsers, filesApps)
        ),
        WorkspaceTemplate(
            id = "job-search",
            name = "Job Search",
            summary = "Browser, Mail, Docs, and Calendar",
            slots = listOf(browsers, mailApps, docsOrNotes, calendarApps)
        ),
        WorkspaceTemplate(
            id = "daily",
            name = "Daily",
            summary = "Browser, Mail, and Messaging",
            slots = listOf(browsers, mailApps, messagingApps)
        ),
        WorkspaceTemplate(
            id = "linux-dev",
            name = "Linux & Dev",
            summary = "Terminal/Linux, Browser, and Files",
            slots = listOf(terminalApps, browsers, filesApps)
        )
    )

    /** Picks at most one best-matching installed app per slot, preserving order and avoiding duplicates. */
    fun matchApps(template: WorkspaceTemplate, installed: List<AppCandidate>): List<String> {
        val chosen = mutableListOf<String>()
        val used = HashSet<String>()
        for (keywords in template.slots) {
            val match = findBest(keywords, installed, used)
            if (match != null) {
                chosen += match.key
                used += match.key
            }
        }
        return chosen
    }

    private fun findBest(keywords: List<String>, installed: List<AppCandidate>, used: Set<String>): AppCandidate? {
        for (keyword in keywords) {
            val needle = keyword.lowercase(Locale.US)
            val byLabel = installed.firstOrNull { app ->
                app.key !in used && app.label.lowercase(Locale.US).contains(needle)
            }
            if (byLabel != null) return byLabel
            val byPkg = installed.firstOrNull { app ->
                app.key !in used && app.packageName.lowercase(Locale.US).contains(needle)
            }
            if (byPkg != null) return byPkg
        }
        return null
    }
}
