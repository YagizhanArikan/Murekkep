package com.example.murekkep.data.preferences

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

internal val Context.murekkepPreferencesDataStore by preferencesDataStore(name = "murekkep_preferences")
private val themeModeKey = stringPreferencesKey("theme_mode")

internal enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

internal class ThemePreferences(context: Context) {
    private val store = context.applicationContext.murekkepPreferencesDataStore

    val themeMode: Flow<ThemeMode> = store.data
        .retryWhen { cause, attempt ->
            if (cause !is IOException) {
                return@retryWhen false
            }

            if (attempt == 0L) {
                Log.w("ThemePreferences", "Could not read theme preferences", cause)
                emit(emptyPreferences())
            }
            delay(1_000)
            true
        }
        .map { preferences ->
            when (preferences[themeModeKey]) {
                "light" -> ThemeMode.LIGHT
                "dark" -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { preferences ->
            preferences.writeThemeMode(mode)
        }
    }
}

internal fun MutablePreferences.writeThemeMode(mode: ThemeMode) {
    when (mode) {
        ThemeMode.SYSTEM -> remove(themeModeKey)
        ThemeMode.LIGHT -> this[themeModeKey] = "light"
        ThemeMode.DARK -> this[themeModeKey] = "dark"
    }
}
