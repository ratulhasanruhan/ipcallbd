package com.appibrium.ipcallbd.data.repo

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.appibrium.ipcallbd.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** App preferences that outlive the account — currently just the theme choice. */
class SettingsRepository(private val context: Context) {

    private val kThemeMode = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        // An unknown value means the enum changed under a stored preference; fall
        // back rather than crash on every launch until the app is reinstalled.
        runCatching { ThemeMode.valueOf(prefs[kThemeMode] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[kThemeMode] = mode.name }
    }
}
