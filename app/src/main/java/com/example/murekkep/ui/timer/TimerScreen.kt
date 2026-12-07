package com.example.murekkep.ui.timer

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.border
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.timer.TimerMode
import com.example.murekkep.timer.TimerOperation
import com.example.murekkep.timer.TimerPhase
import com.example.murekkep.timer.TimerSettings
import com.example.murekkep.timer.TimerSnapshot
import com.example.murekkep.timer.TimerStatus
import com.example.murekkep.timer.formatTimerDuration
import com.example.murekkep.timer.initialPhase
import com.example.murekkep.timer.label
import com.example.murekkep.timer.nextPhase
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.theme.ZenTimerNumerals
import com.example.murekkep.ui.theme.MurekkepTheme
import kotlinx.coroutines.delay

@Composable
internal fun TimerScreen(
    state: TimerSnapshot?,
    issue: Int?,
    notifications: Boolean,
    exactAlarms: Boolean,
    onNotifications: () -> Unit,
    onExactAlarms: () -> Unit,
    onMode: (TimerMode) -> Unit,
    onOperation: (TimerOperation) -> Unit,
    onStart: (TimerSettings) -> Unit,
    onSave: (TimerSettings) -> Unit,
    onRetry: () -> Unit,
    circular: Boolean = true
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state == null) {
            if (issue == null) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            else {
                Text(stringResource(issue))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            return@Column
        }

        val settings = state.settings
        var focus by rememberSaveable(settings.focusMinutes) { mutableStateOf(settings.focusMinutes.toString()) }
        var short by rememberSaveable(settings.shortBreakMinutes) { mutableStateOf(settings.shortBreakMinutes.toString()) }
        var long by rememberSaveable(settings.longBreakMinutes) { mutableStateOf(settings.longBreakMinutes.toString()) }
        var rounds by rememberSaveable(settings.rounds) { mutableStateOf(settings.rounds.toString()) }
        var hours by rememberSaveable(settings.countdownMinutes) { mutableStateOf((settings.countdownMinutes / 60).toString()) }
        var minutes by rememberSaveable(settings.countdownMinutes) { mutableStateOf((settings.countdownMinutes % 60).toString()) }
        var autoBreak by rememberSaveable(settings.autoBreak) { mutableStateOf(settings.autoBreak) }
        var autoFocus by rememberSaveable(settings.autoFocus) { mutableStateOf(settings.autoFocus) }
        var finish by rememberSaveable(settings.finishAlert) { mutableStateOf(settings.finishAlert) }
        var invalid by rememberSaveable { mutableStateOf(false) }
        var showOptions by rememberSaveable { mutableStateOf(false) }

        fun chosenSettings(): TimerSettings? {
            val countdownHours = hours.toIntOrNull()
            val countdownMinutes = minutes.toIntOrNull()
            val countdown = if (countdownHours != null && countdownHours in 0..23 &&
                countdownMinutes != null && countdownMinutes in 0..59
            ) {
                countdownHours * 60 + countdownMinutes
            } else 0
            val changed = settings.copy(
                focusMinutes = if (state.mode == TimerMode.POMODORO) focus.toIntOrNull() ?: 0 else settings.focusMinutes,
                shortBreakMinutes = if (state.mode == TimerMode.POMODORO) short.toIntOrNull() ?: 0 else settings.shortBreakMinutes,
                longBreakMinutes = if (state.mode == TimerMode.POMODORO) long.toIntOrNull() ?: 0 else settings.longBreakMinutes,
                rounds = if (state.mode == TimerMode.POMODORO) rounds.toIntOrNull() ?: 0 else settings.rounds,
                countdownMinutes = if (state.mode == TimerMode.COUNTDOWN) countdown else settings.countdownMinutes,
                autoBreak = autoBreak, autoFocus = autoFocus, finishAlert = finish
            )
            invalid = !changed.valid()
            return changed.takeUnless { invalid }
        }

        TimerModeSelector(state.mode, !state.active) { mode ->
            invalid = false
            onMode(mode)
        }
        TimerDisplay(
            state = state,
            circular = circular,
            onOperation = onOperation,
            onStart = {
                val selected = chosenSettings()
                if (selected == null) showOptions = true else onStart(selected)
            }
        )
        issue?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
        if (!notifications) {
            TimerPermissionPanel(R.string.timer_notifications_hint, R.string.timer_notifications_button, onNotifications)
        }
        if (!exactAlarms) {
            TimerPermissionPanel(R.string.timer_exact_hint, R.string.timer_exact_button, onExactAlarms)
        }
        if (state.mode == TimerMode.POMODORO) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerDurationTile(R.string.stitch_timer_focus, settings.focusMinutes, Modifier.weight(1f)) { showOptions = true }
                TimerDurationTile(R.string.stitch_timer_short, settings.shortBreakMinutes, Modifier.weight(1f)) { showOptions = true }
                TimerDurationTile(R.string.stitch_timer_long, settings.longBreakMinutes, Modifier.weight(1f)) { showOptions = true }
            }
        }
        TextButton(onClick = { showOptions = !showOptions }) { Text(stringResource(R.string.timer_settings)) }
        if (showOptions) PaperPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val enabled = !state.active
                if (state.mode == TimerMode.POMODORO) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerNumber(focus, R.string.timer_focus_minutes, enabled, Modifier.weight(1f)) { focus = it }
                        TimerNumber(short, R.string.timer_short_minutes, enabled, Modifier.weight(1f)) { short = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerNumber(long, R.string.timer_long_minutes, enabled, Modifier.weight(1f)) { long = it }
                        TimerNumber(rounds, R.string.timer_rounds, enabled, Modifier.weight(1f)) { rounds = it }
                    }
                    TimerToggle(R.string.timer_auto_break, autoBreak, enabled) { autoBreak = it }
                    TimerToggle(R.string.timer_auto_focus, autoFocus, enabled) { autoFocus = it }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerNumber(hours, R.string.timer_hours, enabled, Modifier.weight(1f)) { hours = it }
                        TimerNumber(minutes, R.string.timer_minutes, enabled, Modifier.weight(1f)) { minutes = it }
                    }
                }

                TimerToggle(R.string.timer_finish_alert, finish, enabled) { finish = it }
                if (invalid) {
                    Text(
                        stringResource(
                            if (state.mode == TimerMode.COUNTDOWN) R.string.timer_countdown_invalid
                            else R.string.timer_pomodoro_invalid
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(
                    enabled = enabled,
                    onClick = { chosenSettings()?.let(onSave) },
                    modifier = Modifier.align(Alignment.End)
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

@Composable
private fun TimerDurationTile(label: Int, minutes: Int, modifier: Modifier, open: () -> Unit) {
    PaperPanel(modifier) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = open).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall)
            Text(stringResource(R.string.stitch_timer_minutes, minutes), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun TimerModeSelector(mode: TimerMode, enabled: Boolean, onSelect: (TimerMode) -> Unit) {
    PaperPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(4.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (option in TimerMode.entries) {
                val selected = option == mode
                Box(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(MaterialTheme.shapes.small)
                        .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .selectable(selected, enabled = enabled, role = Role.RadioButton) { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(if (option == TimerMode.POMODORO) R.string.timer_pomodoro else R.string.timer_countdown))
                }
            }
        }
    }
}

@Composable
private fun TimerDisplay(state: TimerSnapshot, circular: Boolean, onOperation: (TimerOperation) -> Unit, onStart: () -> Unit) {
    val session = state.session
    val phase = session?.phase ?: initialPhase(state.mode)
    val duration = session?.durationMillis ?: state.settings.duration(phase)
    val remaining by produceState(
        initialValue = session?.remaining(SystemClock.elapsedRealtime()) ?: duration,
        session, duration
    ) {
        if (session?.status == TimerStatus.RUNNING) {
            while (true) {
                value = session.remaining(SystemClock.elapsedRealtime())
                if (value == 0L) break
                delay(((value - 1) % 1000) + 1)
            }
        } else {
            value = session?.remaining(SystemClock.elapsedRealtime()) ?: duration
        }
    }

    PaperPanel(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 320.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val phaseLabel = stringResource(phase.label)
            val completed = session?.completedRounds ?: 0
            val round = when {
                phase == TimerPhase.LONG_BREAK -> state.settings.rounds
                phase == TimerPhase.FOCUS && session?.status != TimerStatus.FINISHED -> completed + 1
                else -> completed
            }
            val detail = if (state.mode == TimerMode.POMODORO) {
                "$phaseLabel · ${round.coerceIn(1, state.settings.rounds)} / ${state.settings.rounds}"
            } else phaseLabel
            val numberStyle = if (circular) MaterialTheme.typography.displayMedium else ZenTimerNumerals
            Box(Modifier.fillMaxWidth().heightIn(min = 200.dp), contentAlignment = Alignment.Center) {
                if (circular) {
                    CircularProgressIndicator(
                        progress = { (remaining.toFloat() / duration).coerceIn(0f, 1f) },
                        modifier = Modifier.size(196.dp),
                        strokeWidth = 5.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(detail, style = MaterialTheme.typography.labelSmall)
                    Text(formatTimerDuration(remaining), style = numberStyle, textAlign = TextAlign.Center)
                    if (!circular) {
                        LinearProgressIndicator(
                            progress = { (remaining.toFloat() / duration).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)
                        )
                    }
                }
            }
            Text(
                stringResource(when (session?.status) {
                    TimerStatus.RUNNING -> R.string.timer_running
                    TimerStatus.PAUSED -> R.string.timer_paused
                    TimerStatus.FINISHED -> R.string.timer_finished
                    null -> R.string.timer_ready
                }),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val next = session?.takeIf { it.status == TimerStatus.FINISHED }?.let { nextPhase(it, state.settings) }
                val label = when {
                    session?.status == TimerStatus.RUNNING -> R.string.timer_pause
                    session?.status == TimerStatus.PAUSED -> R.string.timer_resume
                    next != null -> R.string.timer_next_phase
                    else -> R.string.timer_start
                }
                Button(
                    onClick = {
                        when (label) {
                            R.string.timer_pause -> onOperation(TimerOperation.PAUSE)
                            R.string.timer_resume -> onOperation(TimerOperation.RESUME)
                            R.string.timer_next_phase -> onOperation(TimerOperation.NEXT)
                            else -> onStart()
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.small
                ) { Text(stringResource(label)) }
                IconButton(
                    onClick = { onOperation(TimerOperation.STOP) },
                    enabled = session != null,
                    modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                ) {
                    Icon(painterResource(R.drawable.ic_zen_reset), stringResource(R.string.timer_stop))
                }
            }
        }
    }
}

@Composable
private fun TimerPermissionPanel(@StringRes text: Int, @StringRes label: Int, onClick: () -> Unit) {
    PaperPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onClick) { Text(stringResource(label)) }
        }
    }
}

@Composable
internal fun TimerToggle(@StringRes label: Int, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(label), Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun TimerNumber(value: String, @StringRes label: Int, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(stringResource(label)) },
        modifier = modifier, enabled = enabled, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@PreviewLightDark
@Composable
private fun TimerPreview() {
    MurekkepTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TimerScreen(TimerSnapshot(), null, true, true, {}, {}, {}, {}, {}, {}, {})
        }
    }
}
