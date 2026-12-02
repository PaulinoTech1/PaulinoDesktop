package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

internal data class SessionPrefs(
    val displayId: Int?,
    val sessionOn: Boolean,
    val nanoEnabled: Boolean,
    val screenMirroring: Boolean,
    val tierChoice: TierChoice,
    val folderUri: String?,
    val folderName: String?
)

private val Context.sessionStore by preferencesDataStore(name = "session")
private val displayKey = stringPreferencesKey("external_display")
private val sessionKey = stringPreferencesKey("session_on")
private val nanoKey = stringPreferencesKey("nano_enabled")
private val mirrorKey = stringPreferencesKey("screen_mirroring")
private val tierKey = stringPreferencesKey("tier_override")
private val folderUriKey = stringPreferencesKey("folder_uri")
private val folderNameKey = stringPreferencesKey("folder_name")

internal class SessionStore(private val context: Context) {
    val prefs = context.sessionStore.data.map { stored ->
        SessionPrefs(
            displayId = stored[displayKey]?.toIntOrNull(),
            sessionOn = stored[sessionKey] == "true",
            nanoEnabled = stored[nanoKey] == "true",
            screenMirroring = stored[mirrorKey] == "true",
            tierChoice = TierChoice.parse(stored[tierKey]),
            folderUri = stored[folderUriKey],
            folderName = stored[folderNameKey]
        )
    }

    suspend fun setDisplay(id: Int) {
        context.sessionStore.edit { it[displayKey] = id.toString() }
    }

    suspend fun setSession(on: Boolean) {
        context.sessionStore.edit { it[sessionKey] = if (on) "true" else "false" }
    }

    suspend fun setNano(on: Boolean) {
        context.sessionStore.edit { it[nanoKey] = if (on) "true" else "false" }
    }

    suspend fun setScreenMirroring(on: Boolean) {
        context.sessionStore.edit { it[mirrorKey] = if (on) "true" else "false" }
    }

    suspend fun setTierChoice(choice: TierChoice) {
        context.sessionStore.edit { it[tierKey] = choice.stored }
    }

    suspend fun setFolder(uri: String?, name: String?) {
        context.sessionStore.edit {
            if (uri == null) {
                it.remove(folderUriKey)
                it.remove(folderNameKey)
            } else {
                it[folderUriKey] = uri
                if (name != null) it[folderNameKey] = name else it.remove(folderNameKey)
            }
        }
    }
}
