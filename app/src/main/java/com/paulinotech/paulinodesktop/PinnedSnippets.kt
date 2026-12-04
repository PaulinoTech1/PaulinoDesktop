package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Reusable text snippets pinned by the user (email address, home address, signature, class link, etc.).
 * Saved locally on-device in Preferences DataStore, bounded to keep memory and storage tiny.
 */
internal object PinnedSnippetsPolicy {
    const val LIMIT = 8
    const val MAX_CHARS = 1000

    fun add(current: List<String>, raw: String): List<String> {
        val clean = raw.trim().take(MAX_CHARS)
        if (clean.isEmpty()) return current
        return (listOf(clean) + current.filterNot { it == clean }).take(LIMIT)
    }

    fun remove(current: List<String>, text: String): List<String> =
        current.filterNot { it == text }
}

internal object PinnedSnippetsCodec {
    private fun encodePart(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodePart(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    fun encode(items: List<String>): String =
        items.take(PinnedSnippetsPolicy.LIMIT).joinToString("\n", transform = ::encodePart)

    fun decode(encoded: String): List<String> =
        encoded.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            try {
                decodePart(line).trim().take(PinnedSnippetsPolicy.MAX_CHARS).ifEmpty { null }
            } catch (_: IllegalArgumentException) {
                null
            }
        }.distinct().take(PinnedSnippetsPolicy.LIMIT).toList()
}

private val Context.pinnedSnippetsStore by preferencesDataStore(name = "pinned_snippets")
private val pinnedSnippetsKey = stringPreferencesKey("snippets_v1")

internal class PinnedSnippetsRepository(private val context: Context) {
    val snippets = context.pinnedSnippetsStore.data.map { prefs ->
        prefs[pinnedSnippetsKey]?.let(PinnedSnippetsCodec::decode) ?: emptyList()
    }

    suspend fun pin(text: String) {
        context.pinnedSnippetsStore.edit { prefs ->
            val current = prefs[pinnedSnippetsKey]?.let(PinnedSnippetsCodec::decode) ?: emptyList()
            prefs[pinnedSnippetsKey] = PinnedSnippetsCodec.encode(PinnedSnippetsPolicy.add(current, text))
        }
    }

    suspend fun unpin(text: String) {
        context.pinnedSnippetsStore.edit { prefs ->
            val current = prefs[pinnedSnippetsKey]?.let(PinnedSnippetsCodec::decode) ?: emptyList()
            prefs[pinnedSnippetsKey] = PinnedSnippetsCodec.encode(PinnedSnippetsPolicy.remove(current, text))
        }
    }
}
