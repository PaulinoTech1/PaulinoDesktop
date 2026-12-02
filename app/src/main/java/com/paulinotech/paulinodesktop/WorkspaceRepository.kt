package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.workspaceStore by preferencesDataStore(name = "workspaces")
private val workspaceKey = stringPreferencesKey("profiles_v1")

class WorkspaceRepository(private val context: Context) {
    val profiles = context.workspaceStore.data.map { preferences ->
        preferences[workspaceKey]?.let(WorkspaceCodec::decode) ?: WorkspaceCodec.defaults
    }

    suspend fun update(change: (List<WorkspaceProfile>) -> List<WorkspaceProfile>) {
        context.workspaceStore.edit { preferences ->
            val existing = preferences[workspaceKey]?.let(WorkspaceCodec::decode) ?: WorkspaceCodec.defaults
            preferences[workspaceKey] = WorkspaceCodec.encode(change(existing))
        }
    }
}
