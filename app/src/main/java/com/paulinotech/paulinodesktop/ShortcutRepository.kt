package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.shortcutStore by preferencesDataStore(name = "shortcuts")

object ShortcutSlots {
    private val defaults = listOf("security", "development", "productivity")

    fun resolve(stored: List<String?>, profiles: List<WorkspaceProfile>, index: Int): WorkspaceProfile? {
        if (index !in defaults.indices) return null
        val explicit = stored.getOrNull(index)
        val id = explicit ?: defaults[index]
        if (explicit != null && profiles.none { it.id == explicit }) return null
        return profiles.firstOrNull { it.id == id }
    }
}

class ShortcutRepository(private val context: Context) {
    private val keys = listOf(
        stringPreferencesKey("slot_1"),
        stringPreferencesKey("slot_2"),
        stringPreferencesKey("slot_3")
    )

    val slots = context.shortcutStore.data.map { preferences -> keys.map { preferences[it] } }

    suspend fun assign(index: Int, workspaceId: String) {
        if (index !in keys.indices) return
        context.shortcutStore.edit { it[keys[index]] = workspaceId }
    }
}
