package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.util.Base64

/** Offline plain-text note kept locally on the phone. Designed for instant laptop-style writing even on low-RAM devices. */
data class ScratchNote(
    val id: String,
    val title: String,
    val body: String,
    val updatedAt: Long = 0L
)

internal object ScratchpadPolicy {
    const val LIMIT = 12
    const val MAX_BODY_CHARS = 32_000

    fun wordCount(text: String): Int =
        text.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0

    fun statsLabel(text: String): String {
        val words = wordCount(text)
        val chars = text.length
        val wordUnit = if (words == 1) "word" else "words"
        return "$words $wordUnit · $chars chars"
    }

    fun snippet(body: String, maxChars: Int = 110): String {
        val single = body.trim().replace(Regex("\\s+"), " ")
        if (single.isEmpty()) return "Empty note"
        return if (single.length <= maxChars) single else single.take(maxChars - 1) + "…"
    }

    fun exportFileName(title: String): String {
        val safe = title.trim()
            .replace(Regex("""[\\/:*?"<>|]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(60)
            .ifEmpty { "Note" }
        return if (safe.endsWith(".txt", ignoreCase = true) || safe.endsWith(".md", ignoreCase = true)) safe else "$safe.txt"
    }

    val defaultNote = ScratchNote(
        id = "quick-note",
        title = "Quick note",
        body = "",
        updatedAt = 0L
    )
}

internal object ScratchpadCodec {
    private fun encodePart(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodePart(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    fun encode(notes: List<ScratchNote>): String = notes.take(ScratchpadPolicy.LIMIT).joinToString("\n") { note ->
        val safeBody = note.body.take(ScratchpadPolicy.MAX_BODY_CHARS)
        listOf(note.id, note.title, safeBody, note.updatedAt.toString()).joinToString("|", transform = ::encodePart)
    }

    fun decode(encoded: String): List<ScratchNote> =
        encoded.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            try {
                val parts = line.split("|")
                if (parts.size != 4) null
                else {
                    val id = decodePart(parts[0])
                    val title = decodePart(parts[1]).ifBlank { "Untitled" }
                    val body = decodePart(parts[2]).take(ScratchpadPolicy.MAX_BODY_CHARS)
                    val updated = decodePart(parts[3]).toLongOrNull() ?: 0L
                    if (id.isBlank()) null else ScratchNote(id, title, body, updated)
                }
            } catch (_: IllegalArgumentException) {
                null
            }
        }.take(ScratchpadPolicy.LIMIT).toList()
}

private val Context.scratchpadStore by preferencesDataStore(name = "scratchpad")
private val scratchpadKey = stringPreferencesKey("notes_v1")

internal class ScratchpadRepository(private val context: Context) {
    val notes = context.scratchpadStore.data.map { prefs ->
        val decoded = prefs[scratchpadKey]?.let(ScratchpadCodec::decode).orEmpty()
        if (decoded.isEmpty()) listOf(ScratchpadPolicy.defaultNote) else decoded
    }

    suspend fun update(change: (List<ScratchNote>) -> List<ScratchNote>) {
        context.scratchpadStore.edit { prefs ->
            val current = prefs[scratchpadKey]?.let(ScratchpadCodec::decode).orEmpty()
                .ifEmpty { listOf(ScratchpadPolicy.defaultNote) }
            val next = change(current).take(ScratchpadPolicy.LIMIT)
                .ifEmpty { listOf(ScratchpadPolicy.defaultNote) }
            prefs[scratchpadKey] = ScratchpadCodec.encode(next)
        }
    }
}
