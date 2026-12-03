package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    DARK, LIGHT, SYSTEM;
    companion object {
        fun parse(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: DARK
    }
}

private val Context.appearanceStore by preferencesDataStore(name = "appearance")
private val themeKey = stringPreferencesKey("theme_mode")
private val wallpaperKey = stringPreferencesKey("wallpaper")

class AppearanceRepository(private val context: Context) {
    val themeMode = context.appearanceStore.data.map { ThemeMode.parse(it[themeKey]) }
    val wallpaper = context.appearanceStore.data.map { DesktopWallpaper.parse(it[wallpaperKey]) }
    suspend fun setTheme(mode: ThemeMode) {
        context.appearanceStore.edit { it[themeKey] = mode.name }
    }
    suspend fun setWallpaper(choice: DesktopWallpaper) {
        context.appearanceStore.edit { it[wallpaperKey] = choice.name }
    }
}
