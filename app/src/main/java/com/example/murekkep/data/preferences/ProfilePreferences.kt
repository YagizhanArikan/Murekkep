package com.example.murekkep.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal val nameStepCompletedKey = booleanPreferencesKey("onboarding_name_completed")
internal val displayNameKey = stringPreferencesKey("display_name")
internal val educationLevelKey = stringPreferencesKey("education_level")
internal val onboardingPreferencesPendingKey = booleanPreferencesKey("onboarding_preferences_pending")
internal val remindersEnabledKey = booleanPreferencesKey("reminders_enabled")

internal enum class EducationLevel(val key: String, val grade: Int? = null) {
    GRADE_5("grade_5", 5),
    GRADE_6("grade_6", 6),
    GRADE_7("grade_7", 7),
    GRADE_8("grade_8", 8),
    GRADE_9("grade_9", 9),
    GRADE_10("grade_10", 10),
    GRADE_11("grade_11", 11),
    GRADE_12("grade_12", 12),
    GRADUATE("graduate"),
    UNIVERSITY("university"),
    OTHER("other")
}

internal data class ProfileSetupPreferences(
    val isNameStepCompleted: Boolean,
    val displayName: String?,
    val educationLevel: EducationLevel?,
    val preferencesPending: Boolean = false,
    val remindersEnabled: Boolean = false
)

internal class ProfilePreferences(context: Context) {
    private val store = context.applicationContext.murekkepPreferencesDataStore

    val setup: Flow<ProfileSetupPreferences> = store.data.map { preferences ->
        val levelKey = preferences[educationLevelKey]
        ProfileSetupPreferences(
            isNameStepCompleted = preferences[nameStepCompletedKey] == true,
            displayName = preferences[displayNameKey],
            educationLevel = EducationLevel.entries.firstOrNull { it.key == levelKey },
            preferencesPending = preferences[onboardingPreferencesPendingKey] == true,
            remindersEnabled = preferences[remindersEnabledKey] == true
        )
    }.distinctUntilChanged()

    suspend fun completeNameStep(displayName: String?) {
        store.edit { preferences ->
            if (displayName == null) {
                preferences.remove(displayNameKey)
            } else {
                preferences[displayNameKey] = displayName
            }
            preferences[nameStepCompletedKey] = true
        }
    }

    suspend fun completeEducationStep(level: EducationLevel) {
        store.edit { preferences ->
            preferences[educationLevelKey] = level.key
            preferences[onboardingPreferencesPendingKey] = true
        }
    }

    suspend fun completePreferencesStep(themeMode: ThemeMode, remindersEnabled: Boolean) {
        store.edit { preferences ->
            preferences.writeThemeMode(themeMode)
            preferences[remindersEnabledKey] = remindersEnabled
            preferences.remove(onboardingPreferencesPendingKey)
        }
    }

    suspend fun updateProfile(name: String?, level: EducationLevel, remindersEnabled: Boolean) {
        store.edit { preferences ->
            if (name == null) preferences.remove(displayNameKey)
            else preferences[displayNameKey] = name
            preferences[educationLevelKey] = level.key
            preferences[remindersEnabledKey] = remindersEnabled
        }
    }
}
