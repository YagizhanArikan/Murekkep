package com.example.murekkep.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.preferences.ThemeMode
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.PaperSectionTitle
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.ui.theme.label

@Composable
internal fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSubjectsClick: () -> Unit,
    onProfileClick: () -> Unit = {},
    displayName: String? = null,
    educationTitle: String? = null,
    reminderContent: @Composable () -> Unit = {},
    resetContent: @Composable () -> Unit = {},
    timerAlertSettings: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperSectionTitle(stringResource(R.string.settings_profile))
            PaperPanel {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    ProfileValueRow(R.string.zen_profile_name, displayName, onProfileClick)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileValueRow(R.string.zen_profile_education, educationTitle, onProfileClick)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperSectionTitle(stringResource(R.string.settings_appearance))
            ThemeModePicker(themeMode, onThemeModeChange)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperSectionTitle(stringResource(R.string.reminder_settings_title))
            reminderContent()
            timerAlertSettings()
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperSectionTitle(stringResource(R.string.settings_subject_management))
            SettingsLink(stringResource(R.string.subjects_title), onSubjectsClick)
        }
        resetContent()
    }
}

@Composable
private fun ProfileValueRow(label: Int, value: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value ?: "—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ThemeModePicker(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    PaperPanel {
        Row(
            modifier = Modifier.fillMaxWidth().background(colors.surfaceVariant)
                .padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)) {
                val selected = themeMode == mode
                Box(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                        .background(if (selected) colors.surface else Color.Transparent)
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onThemeModeChange(mode) }
                        )
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(mode.label),
                        style = if (selected) MaterialTheme.typography.labelLarge
                            else MaterialTheme.typography.bodyMedium,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsLink(title: String, onClick: () -> Unit) {
    PaperPanel {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_forward),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsPreview() {
    MurekkepTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            SettingsScreen(ThemeMode.SYSTEM, {}, {})
        }
    }
}
