package com.example.murekkep.ui.onboarding

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.murekkep.R
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.data.preferences.ProfilePreferences
import com.example.murekkep.data.preferences.ProfileSetupPreferences
import com.example.murekkep.data.preferences.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private const val MAX_DISPLAY_NAME_LENGTH = 40

internal enum class ProfileSetupStatus {
    LOADING,
    NAME_REQUIRED,
    EDUCATION_REQUIRED,
    PREFERENCES_REQUIRED,
    COMPLETE,
    LOAD_ERROR
}

internal data class NameStepForm(
    val name: String = "",
    val isSaving: Boolean = false,
    @get:StringRes val error: Int? = null
)

internal data class EducationStepForm(
    val selected: EducationLevel? = null,
    val isSaving: Boolean = false,
    val hasError: Boolean = false
)

internal data class PreferencesStepState(val isSaving: Boolean = false, val hasError: Boolean = false)

internal data class ProfileEditorState(
    val profile: ProfileSetupPreferences,
    val isSaving: Boolean = false,
    @get:StringRes val error: Int? = null
)

internal class ProfileSetupViewModel(private val preferences: ProfilePreferences) : ViewModel() {
    private val mutableStatus = MutableStateFlow(ProfileSetupStatus.LOADING)
    val status = mutableStatus.asStateFlow()

    private val mutableDisplayName = MutableStateFlow<String?>(null)
    val displayName = mutableDisplayName.asStateFlow()

    private val mutableForm = MutableStateFlow(NameStepForm())
    val form = mutableForm.asStateFlow()

    private val mutableEducation = MutableStateFlow(EducationStepForm())
    val education = mutableEducation.asStateFlow()

    private var currentProfile: ProfileSetupPreferences? = null

    private val mutablePreferencesStep = MutableStateFlow(PreferencesStepState())
    val preferencesStep = mutablePreferencesStep.asStateFlow()

    private val mutableProfileEditor = MutableStateFlow<ProfileEditorState?>(null)
    val profileEditor = mutableProfileEditor.asStateFlow()

    init {
        observeSetup()
    }

    fun retryLoading() {
        if (mutableStatus.value == ProfileSetupStatus.LOAD_ERROR) {
            observeSetup()
        }
    }

    fun changeName(name: String) {
        val form = mutableForm.value
        if (!form.isSaving) {
            mutableForm.value = form.copy(name = name, error = null)
        }
    }

    fun continueWithName() {
        val form = mutableForm.value
        if (form.isSaving) return
        val name = form.name.trim()
        if (name.isEmpty() || name.codePointCount(0, name.length) > MAX_DISPLAY_NAME_LENGTH) {
            mutableForm.value = form.copy(error = R.string.onboarding_name_length_error)
            return
        }
        completeNameStep(name)
    }

    fun skipName() = completeNameStep(null)

    private fun completeNameStep(name: String?) {
        val form = mutableForm.value
        if (form.isSaving || mutableStatus.value != ProfileSetupStatus.NAME_REQUIRED) return
        mutableForm.value = form.copy(isSaving = true, error = null)

        viewModelScope.launch {
            try {
                preferences.completeNameStep(name)
            } catch (error: IOException) {
                Log.e("ProfileSetupViewModel", "Could not save the name step", error)
                mutableForm.value = form.copy(error = R.string.onboarding_name_save_error)
            }
        }
    }

    fun selectEducation(level: EducationLevel) {
        val form = mutableEducation.value
        if (!form.isSaving) {
            mutableEducation.value = form.copy(selected = level, hasError = false)
        }
    }

    fun continueWithEducation() {
        val form = mutableEducation.value
        val level = form.selected ?: return
        if (form.isSaving || mutableStatus.value != ProfileSetupStatus.EDUCATION_REQUIRED) return
        mutableEducation.value = form.copy(isSaving = true, hasError = false)

        viewModelScope.launch {
            try {
                preferences.completeEducationStep(level)
            } catch (error: IOException) {
                Log.e("ProfileSetupViewModel", "Could not save education level", error)
                mutableEducation.value = form.copy(hasError = true)
            }
        }
    }

    fun finishSetup(themeMode: ThemeMode, remindersEnabled: Boolean) {
        if (status.value != ProfileSetupStatus.PREFERENCES_REQUIRED || preferencesStep.value.isSaving) return
        mutablePreferencesStep.value = PreferencesStepState(isSaving = true)
        viewModelScope.launch {
            try {
                preferences.completePreferencesStep(themeMode, remindersEnabled)
            } catch (error: IOException) {
                Log.e("ProfileSetupViewModel", "Could not save onboarding preferences", error)
                mutablePreferencesStep.value = PreferencesStepState(hasError = true)
            }
        }
    }

    fun openProfileEditor() {
        val profile = currentProfile ?: return
        if (profile.educationLevel != null && profileEditor.value == null) {
            mutableProfileEditor.value = ProfileEditorState(profile)
        }
    }

    fun closeProfileEditor() {
        if (profileEditor.value?.isSaving == false) mutableProfileEditor.value = null
    }

    fun saveProfile(name: String, education: EducationLevel, remindersEnabled: Boolean) {
        val editor = profileEditor.value ?: return
        if (editor.isSaving) return
        val trimmedName = name.trim()
        if (trimmedName.codePointCount(0, trimmedName.length) > MAX_DISPLAY_NAME_LENGTH) {
            mutableProfileEditor.value = editor.copy(error = R.string.profile_name_length_error)
            return
        }
        mutableProfileEditor.value = editor.copy(isSaving = true, error = null)
        viewModelScope.launch {
            try {
                preferences.updateProfile(trimmedName.ifEmpty { null }, education, remindersEnabled)
                mutableProfileEditor.value = null
            } catch (error: IOException) {
                Log.e("ProfileSetupViewModel", "Could not save profile preferences", error)
                mutableProfileEditor.value = editor.copy(error = R.string.onboarding_preferences_save_error)
            }
        }
    }

    private fun observeSetup() {
        mutableStatus.value = ProfileSetupStatus.LOADING
        viewModelScope.launch {
            preferences.setup
                .catch { error ->
                    if (error !is IOException) throw error
                    Log.e("ProfileSetupViewModel", "Could not read setup preferences", error)
                    mutableStatus.value = ProfileSetupStatus.LOAD_ERROR
                }
                .collect { setup ->
                    val next = when {
                        !setup.isNameStepCompleted -> ProfileSetupStatus.NAME_REQUIRED
                        setup.educationLevel == null -> ProfileSetupStatus.EDUCATION_REQUIRED
                        setup.preferencesPending -> ProfileSetupStatus.PREFERENCES_REQUIRED
                        else -> ProfileSetupStatus.COMPLETE
                    }
                    currentProfile = setup
                    mutableDisplayName.value = setup.displayName
                    if (!setup.preferencesPending) mutablePreferencesStep.value = PreferencesStepState()
                    mutableStatus.value = next
                    if (next != ProfileSetupStatus.NAME_REQUIRED) {
                        mutableForm.value = NameStepForm()
                    }
                    if (next != ProfileSetupStatus.EDUCATION_REQUIRED) {
                        mutableEducation.value = EducationStepForm()
                    }
                }
        }
    }
}
