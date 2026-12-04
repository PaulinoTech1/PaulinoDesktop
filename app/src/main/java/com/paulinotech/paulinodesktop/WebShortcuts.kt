package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.util.Base64

/** A pinned website that opens in the user's browser like a lightweight Chromebook web app. */
data class WebShortcut(val id: String, val title: String, val url: String)

internal object WebShortcutPolicy {
    const val LIMIT = 24

    /** Normalizes a typed web address to http/https only. Rejects file:, javascript:, blank, or hostless strings. */
    fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val lower = trimmed.lowercase()
        val withScheme = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
            "://" in trimmed -> return null
            trimmed.startsWith("javascript:", ignoreCase = true) ||
                trimmed.startsWith("data:", ignoreCase = true) ||
                trimmed.startsWith("file:", ignoreCase = true) ||
                trimmed.startsWith("content:", ignoreCase = true) -> return null
            else -> "https://$trimmed"
        }
        val afterScheme = withScheme.substringAfter("://", "")
        val host = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (host.isEmpty() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) return null
        return withScheme
    }

    fun hostLabel(url: String): String =
        url.substringAfter("://", url)
            .substringBefore('/')
            .substringBefore('?')
            .removePrefix("www.")

    fun defaultTitle(url: String): String {
        val host = hostLabel(url)
        val first = host.substringBefore('.').ifBlank { host }
        return first.replaceFirstChar { it.uppercase() }
    }

    /** Optional starter web apps that help turn a low-storage phone into a school or work laptop. */
    val starterPresets = listOf(
        WebShortcut("preset-docs", "Google Docs", "https://docs.google.com"),
        WebShortcut("preset-sheets", "Google Sheets", "https://sheets.google.com"),
        WebShortcut("preset-mail", "Gmail", "https://mail.google.com"),
        WebShortcut("preset-wikipedia", "Wikipedia", "https://www.wikipedia.org"),
        WebShortcut("preset-khan", "Khan Academy", "https://www.khanacademy.org"),
        WebShortcut("preset-calendar", "Calendar", "https://calendar.google.com")
    )
}

internal object WebShortcutCodec {
    private fun encodePart(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodePart(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    fun encode(items: List<WebShortcut>): String = items.take(WebShortcutPolicy.LIMIT).joinToString("\n") { item ->
        listOf(item.id, item.title, item.url).joinToString("|", transform = ::encodePart)
    }

    fun decode(encoded: String): List<WebShortcut> =
        encoded.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            try {
                val parts = line.split("|")
                if (parts.size != 3) null
                else {
                    val id = decodePart(parts[0])
                    val title = decodePart(parts[1])
                    val url = WebShortcutPolicy.normalizeUrl(decodePart(parts[2])) ?: return@mapNotNull null
                    if (id.isBlank() || title.isBlank()) null else WebShortcut(id, title, url)
                }
            } catch (_: IllegalArgumentException) {
                null
            }
        }.take(WebShortcutPolicy.LIMIT).toList()
}

private val Context.webShortcutStore by preferencesDataStore(name = "web_shortcuts")
private val webShortcutsKey = stringPreferencesKey("shortcuts_v1")

internal class WebShortcutRepository(private val context: Context) {
    val shortcuts = context.webShortcutStore.data.map { prefs ->
        prefs[webShortcutsKey]?.let(WebShortcutCodec::decode) ?: emptyList()
    }

    suspend fun update(change: (List<WebShortcut>) -> List<WebShortcut>) {
        context.webShortcutStore.edit { prefs ->
            val current = prefs[webShortcutsKey]?.let(WebShortcutCodec::decode) ?: emptyList()
            prefs[webShortcutsKey] = WebShortcutCodec.encode(change(current).take(WebShortcutPolicy.LIMIT))
        }
    }
}
