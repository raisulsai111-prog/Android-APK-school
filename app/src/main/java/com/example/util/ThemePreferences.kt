package com.example.util

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AppThemeMode(val storageKey: String, val labelBn: String) {
    SYSTEM("SYSTEM", "সিস্টেম"),
    LIGHT("LIGHT", "হোয়াইট"),
    DARK("DARK", "ডার্ক");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode {
            return entries.firstOrNull { it.storageKey.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM
        }
    }
}

private val Context.themeDataStore by preferencesDataStore(name = "rafiqraju_theme_prefs")

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext

    val themeModeFlow: Flow<AppThemeMode> = appContext.themeDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppThemeMode.fromRaw(prefs[KEY_THEME_MODE])
        }

    suspend fun setThemeMode(mode: AppThemeMode) {
        appContext.themeDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageKey
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
