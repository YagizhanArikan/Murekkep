package com.example.murekkep.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.data.preferences.ThemeMode
import com.example.murekkep.ui.components.PaperDialog
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.PaperSectionTitle
import com.example.murekkep.ui.settings.ThemeModePicker
import com.example.murekkep.ui.theme.MurekkepTheme

@Composable
internal fun PreferencesStepScreen(
    initialThemeMode: ThemeMode,
    state: PreferencesStepState,
    onFinish: (ThemeMode, Boolean) -> Unit
) {
    var themeMode by rememberSaveable { mutableStateOf(initialThemeMode) }
    var remindersEnabled by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.onboarding_preferences_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
        PaperSectionTitle(stringResource(R.string.theme_title))
        ThemeModePicker(themeMode, { themeMode = it }, enabled = !state.isSaving)
        PaperPanel(Modifier.fillMaxWidth()) {
            RemindersPreference(remindersEnabled, !state.isSaving) { remindersEnabled = it }
        }
        Text(
            stringResource(R.string.onboarding_program_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (state.hasError) {
            Text(
                stringResource(R.string.onboarding_preferences_save_error),
                color = MaterialTheme.colorScheme.error
            )
        }
        Button(
            onClick = { onFinish(themeMode, remindersEnabled) },
            enabled = !state.isSaving,
            modifier = Modifier.align(Alignment.End),
            shape = MaterialTheme.shapes.small
        ) {
            Text(stringResource(R.string.onboarding_finish))
        }
    }
}

@Composable
internal fun ProfileEditorDialog(
    state: ProfileEditorState,
    onSave: (String, EducationLevel, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val initialEducation = state.profile.educationLevel ?: return
    var name by rememberSaveable { mutableStateOf(state.profile.displayName.orEmpty()) }
    var education by rememberSaveable { mutableStateOf(initialEducation) }
    var remindersEnabled by rememberSaveable { mutableStateOf(state.profile.remindersEnabled) }
    var educationMenuOpen by rememberSaveable { mutableStateOf(false) }

    PaperDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_profile_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.profile_optional_name)) },
                    singleLine = true,
                    keyboardOptions = NameKeyboardOptions,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.profile_education_label))
                Box {
                    OutlinedButton(
                        onClick = { educationMenuOpen = true },
                        enabled = !state.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(educationLabel(education))
                    }
                    DropdownMenu(
                        expanded = educationMenuOpen,
                        onDismissRequest = { educationMenuOpen = false }
                    ) {
                        for (level in EducationLevel.entries) {
                            if (level == EducationLevel.GRADE_9 || level == EducationLevel.GRADUATE) {
                                HorizontalDivider()
                            }
                            DropdownMenuItem(
                                text = { Text(educationLabel(level)) },
                                onClick = {
                                    education = level
                                    educationMenuOpen = false
                                }
                            )
                        }
                    }
                }
                RemindersPreference(remindersEnabled, !state.isSaving) { remindersEnabled = it }
                state.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, education, remindersEnabled) },
                enabled = !state.isSaving,
                shape = MaterialTheme.shapes.small
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSaving) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun RemindersPreference(checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.reminders_preference))
            Text(
                stringResource(R.string.reminders_preference_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun educationLabel(level: EducationLevel): String {
    val grade = level.grade
    if (grade != null) return stringResource(R.string.education_grade, grade)
    return stringResource(
        when (level) {
            EducationLevel.GRADUATE -> R.string.education_graduate
            EducationLevel.UNIVERSITY -> R.string.education_university
            else -> R.string.education_other
        }
    )
}

@PreviewLightDark
@Composable
private fun PreferencesStepPreview() {
    MurekkepTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PreferencesStepScreen(ThemeMode.SYSTEM, PreferencesStepState()) { _, _ -> }
        }
    }
}
