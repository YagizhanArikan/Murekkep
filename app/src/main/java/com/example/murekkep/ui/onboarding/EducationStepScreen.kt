package com.example.murekkep.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.PaperSectionTitle

@Composable
internal fun EducationStepScreen(
    form: EducationStepForm,
    onSelect: (EducationLevel) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_education_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() }
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val gradeGroups = listOf(
                R.string.education_middle_school to 5..8,
                R.string.education_high_school to 9..12
            )
            for ((group, grades) in gradeGroups) {
                PaperSectionTitle(stringResource(group), Modifier.padding(top = 8.dp))
                PaperPanel(Modifier.fillMaxWidth()) {
                    Column {
                        for (level in EducationLevel.entries) {
                            val grade = level.grade ?: continue
                            if (grade in grades) {
                                EducationOption(
                                    title = educationLabel(level),
                                    selected = level == form.selected,
                                    enabled = !form.isSaving,
                                    onClick = { onSelect(level) }
                                )
                            }
                        }
                    }
                }
            }
            PaperSectionTitle(
                stringResource(R.string.education_other_statuses),
                Modifier.padding(top = 12.dp)
            )
            PaperPanel(Modifier.fillMaxWidth()) {
                Column {
                    for (level in EducationLevel.entries) {
                        if (level.grade != null) continue
                        EducationOption(
                            title = educationLabel(level),
                            selected = level == form.selected,
                            enabled = !form.isSaving,
                            onClick = { onSelect(level) }
                        )
                    }
                }
            }
        }

        if (form.hasError) {
            Text(
                text = stringResource(R.string.onboarding_education_save_error),
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = onContinue,
            enabled = form.selected != null && !form.isSaving,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.onboarding_continue))
        }
    }
}

@Composable
private fun EducationOption(title: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        trailingContent = { RadioButton(selected = selected, onClick = null, enabled = enabled) },
        modifier = Modifier.background(
            if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ).selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick
        )
    )
}
