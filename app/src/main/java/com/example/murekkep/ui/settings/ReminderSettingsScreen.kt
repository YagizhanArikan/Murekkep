package com.example.murekkep.ui.settings

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.murekkep.R
import com.example.murekkep.data.preferences.ReminderPreferences
import com.example.murekkep.data.preferences.ReminderSettings
import com.example.murekkep.data.preferences.ReminderTone
import com.example.murekkep.ui.components.PaperPanel
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun ReminderSettingsScreen(preferences: ReminderPreferences) {
    val settings by preferences.settings.collectAsStateWithLifecycle(initialValue = null)
    val current = settings ?: return
    val scope = rememberCoroutineScope()
    fun change(transform: (ReminderSettings) -> ReminderSettings) {
        scope.launch { preferences.update(transform) }
    }

    val context = LocalContext.current
    val manager = remember(context) { NotificationManagerCompat.from(context) }
    var allowed by remember { mutableStateOf(manager.areNotificationsEnabled()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = manager.areNotificationsEnabled()
    }
    LifecycleResumeEffect(manager) {
        allowed = manager.areNotificationsEnabled()
        onPauseOrDispose { }
    }

    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ReminderSwitch(R.string.reminder_master, current.enabled) { value -> change { it.copy(enabled = value) } }
        if (current.enabled && !allowed) {
            Text(stringResource(R.string.reminder_permission_message))
            Button(onClick = {
                val activity = context as? Activity
                if (Build.VERSION.SDK_INT >= 33 && activity != null && (!asked ||
                        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS))
                ) {
                    asked = true
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val intent = if (Build.VERSION.SDK_INT >= 26) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
                    }
                    context.startActivity(intent)
                }
            }) { Text(stringResource(R.string.reminder_permission_action)) }
        }
        if (current.enabled) {
            ReminderTime(R.string.reminder_window_start, current.windowStart) { value ->
                change { it.copy(windowStart = value) }
            }
            ReminderTime(R.string.reminder_window_end, current.windowEnd) { value ->
                change { it.copy(windowEnd = value) }
            }
            Text(stringResource(R.string.reminder_window_hint))
            ReminderSwitch(R.string.reminder_lesson, current.lesson) { value -> change { it.copy(lesson = value) } }
            ReminderSwitch(R.string.reminder_missing, current.missingRecord) { value -> change { it.copy(missingRecord = value) } }
            ReminderSwitch(R.string.reminder_inactivity, current.inactivity) { value -> change { it.copy(inactivity = value) } }
            ReminderSwitch(R.string.reminder_summary, current.summary) { value -> change { it.copy(summary = value) } }
            ReminderSwitch(R.string.reminder_empty, current.emptyDay) { value -> change { it.copy(emptyDay = value) } }
            ReminderChoice(R.string.reminder_lead, current.leadMinutes, listOf(5, 15, 30), {
                stringResource(R.string.reminder_minutes_value, it)
            }) { value -> change { it.copy(leadMinutes = value) } }
            ReminderChoice(R.string.reminder_idle, current.inactivityHours, listOf(2, 4, 6), {
                stringResource(R.string.reminder_hours_value, it)
            }) { value -> change { it.copy(inactivityHours = value) } }
            ReminderChoice(R.string.reminder_limit, current.dailyLimit, listOf(1, 2, 3), { it.toString() }) { value ->
                change { it.copy(dailyLimit = value) }
            }
            ReminderChoice(R.string.reminder_tone, current.tone, ReminderTone.entries, {
                stringResource(when (it) {
                    ReminderTone.SERIOUS -> R.string.reminder_serious
                    ReminderTone.FRIENDLY -> R.string.reminder_friendly
                    ReminderTone.PLAYFUL -> R.string.reminder_playful
                })
            }) { value -> change { it.copy(tone = value) } }
        }
    }
}

@Composable
private fun ReminderSwitch(label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    PaperPanel {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(label), Modifier.weight(1f))
            Switch(checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun ReminderTime(label: Int, minutes: Int, onChange: (Int) -> Unit) {
    val context = LocalContext.current
    val title = stringResource(label)
    ReminderRow(title, String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)) {
        TimePickerDialog(context, { _, hour, minute -> onChange(hour * 60 + minute) },
            minutes / 60, minutes % 60, true).apply { setTitle(title) }.show()
    }
}

@Composable
private fun <T> ReminderChoice(
    label: Int,
    current: T,
    choices: List<T>,
    valueLabel: @Composable (T) -> String,
    onChange: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        ReminderRow(stringResource(label), valueLabel(current)) { open = true }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            for (choice in choices) {
                DropdownMenuItem(text = { Text(valueLabel(choice)) }, onClick = {
                    open = false
                    onChange(choice)
                })
            }
        }
    }
}

@Composable
private fun ReminderRow(title: String, value: String, onClick: () -> Unit) {
    PaperPanel {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.weight(1f))
            Text(value)
        }
    }
}
