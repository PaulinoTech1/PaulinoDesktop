package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.recentStore by preferencesDataStore(name = "recents")
private val recentKey = stringPreferencesKey("recent_app_keys")
private const val RECENT_LIMIT = 8

class RecentRepository(private val context: Context) {
    val recents = context.recentStore.data.map { preferences ->
        preferences[recentKey]?.lines()?.filter { it.isNotBlank() }?.take(RECENT_LIMIT) ?: emptyList()
    }

    suspend fun remember(appKey: String) {
        context.recentStore.edit { preferences ->
            val keys = preferences[recentKey]?.lines()?.filter { it.isNotBlank() }?.toMutableList() ?: mutableListOf()
            keys.remove(appKey)
            keys.add(0, appKey)
            preferences[recentKey] = keys.take(RECENT_LIMIT).joinToString("\n")
        }
    }
}
