package com.example.mobileapp.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal enum class ThemeMode(val storedValue: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
}

private val Context.appearanceDataStore by preferencesDataStore("appearance")
private val themeKey = stringPreferencesKey("theme")

internal class AppearancePreferences(context: Context) {
    private val dataStore = context.applicationContext.appearanceDataStore

    val theme = dataStore.data
        .map { preferences ->
            ThemeMode.entries.firstOrNull { it.storedValue == preferences[themeKey] } ?: ThemeMode.System
        }
        .catch { error ->
            if (error is IOException) emit(ThemeMode.System) else throw error
        }

    suspend fun setTheme(theme: ThemeMode) {
        dataStore.edit { it[themeKey] = theme.storedValue }
    }
}
