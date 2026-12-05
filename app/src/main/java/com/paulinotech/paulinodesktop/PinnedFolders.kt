package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.util.Base64

/** A user-chosen SAF folder pinned in the Files sidebar (e.g. Documents, Downloads, School). */
data class PinnedFolder(val uri: String, val name: String)

internal object PinnedFoldersPolicy {
    const val LIMIT = 4

    fun addOrUpdate(current: List<PinnedFolder>, uri: String, name: String): List<PinnedFolder> {
        val cleanUri = uri.trim()
        val cleanName = name.trim().ifEmpty { "Folder" }
        if (cleanUri.isEmpty()) return current
        val rest = current.filterNot { it.uri == cleanUri }
        return (listOf(PinnedFolder(cleanUri, cleanName)) + rest).take(LIMIT)
    }

    fun remove(current: List<PinnedFolder>, uri: String): List<PinnedFolder> =
        current.filterNot { it.uri == uri }
}

internal object PinnedFoldersCodec {
    private fun encodePart(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodePart(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    fun encode(folders: List<PinnedFolder>): String =
        folders.take(PinnedFoldersPolicy.LIMIT).joinToString("\n") { folder ->
            listOf(folder.uri, folder.name).joinToString("|", transform = ::encodePart)
        }

    fun decode(encoded: String): List<PinnedFolder> =
        encoded.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            try {
                val parts = line.split("|")
                if (parts.size != 2) null
                else {
                    val uri = decodePart(parts[0]).trim()
                    val name = decodePart(parts[1]).trim().ifEmpty { "Folder" }
                    if (uri.isEmpty()) null else PinnedFolder(uri, name)
                }
            } catch (_: IllegalArgumentException) {
                null
            }
        }.distinctBy { it.uri }.take(PinnedFoldersPolicy.LIMIT).toList()
}

private val Context.pinnedFoldersStore by preferencesDataStore(name = "pinned_folders")
private val pinnedFoldersKey = stringPreferencesKey("folders_v1")

internal class PinnedFoldersRepository(private val context: Context) {
    val folders = context.pinnedFoldersStore.data.map { prefs ->
        prefs[pinnedFoldersKey]?.let(PinnedFoldersCodec::decode) ?: emptyList()
    }

    suspend fun add(uri: String, name: String) {
        context.pinnedFoldersStore.edit { prefs ->
            val current = prefs[pinnedFoldersKey]?.let(PinnedFoldersCodec::decode) ?: emptyList()
            prefs[pinnedFoldersKey] = PinnedFoldersCodec.encode(PinnedFoldersPolicy.addOrUpdate(current, uri, name))
        }
    }

    suspend fun remove(uri: String) {
        context.pinnedFoldersStore.edit { prefs ->
            val current = prefs[pinnedFoldersKey]?.let(PinnedFoldersCodec::decode) ?: emptyList()
            prefs[pinnedFoldersKey] = PinnedFoldersCodec.encode(PinnedFoldersPolicy.remove(current, uri))
        }
    }
}
