package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.favoriteStore by preferencesDataStore(name = "favorites")
private val favoriteKey = stringPreferencesKey("ordered_app_keys")

class FavoriteRepository(private val context: Context) {
    val favorites = context.favoriteStore.data.map { preferences ->
        preferences[favoriteKey]?.lines()?.filter { it.isNotBlank() } ?: emptyList()
    }

    suspend fun toggle(appKey: String) {
        context.favoriteStore.edit { preferences ->
            val keys = preferences[favoriteKey]?.lines()?.filter { it.isNotBlank() }?.toMutableList()
                ?: mutableListOf()
            if (!keys.remove(appKey)) keys.add(appKey)
            preferences[favoriteKey] = keys.joinToString("\n")
        }
    }

    suspend fun move(appKey: String, delta: Int) {
        context.favoriteStore.edit { preferences ->
            val keys = preferences[favoriteKey]?.lines()?.filter { it.isNotBlank() }?.toMutableList() ?: return@edit
            val from = keys.indexOf(appKey)
            val to = from + delta
            if (from < 0 || to !in keys.indices) return@edit
            keys.add(to, keys.removeAt(from))
            preferences[favoriteKey] = keys.joinToString("\n")
        }
    }
}
