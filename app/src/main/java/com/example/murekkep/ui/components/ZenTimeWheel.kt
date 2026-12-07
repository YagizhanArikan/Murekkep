package com.example.murekkep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.murekkep.R
import com.example.murekkep.logic.formatScheduleTime
import com.example.murekkep.ui.theme.ZenTime
import kotlinx.coroutines.launch

@Composable
internal fun ZenTimeRange(
    start: Int?,
    end: Int?,
    enabled: Boolean,
    allowEndOfDay: Boolean = true,
    minuteStep: Int = 5,
    onChange: (Int?, Int?) -> Unit
) {
    var target by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((index, value) in listOf(start, end).withIndex()) {
            val title = stringResource(if (index == 0) R.string.schedule_start else R.string.schedule_end)
            OutlinedButton(
                onClick = { target = index + 1 },
                enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                shape = MaterialTheme.shapes.small,
                border = androidx.compose.foundation.BorderStroke(if (target == index + 1) 2.dp else 1.dp,
                    if (target == index + 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, style = MaterialTheme.typography.labelSmall)
                    Text(value?.let(::formatScheduleTime) ?: "—", style = ZenTime)
                }
            }
        }
    }
    if (start != null && end != null && end > start) {
        Text(stringResource(R.string.zen_range_duration, end - start), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (target != 0) {
        val selectingStart = target == 1
        ZenTimeWheel(
            title = stringResource(if (selectingStart) R.string.schedule_start else R.string.schedule_end),
            initial = (if (selectingStart) start else end ?: start) ?: 0,
            allowEndOfDay = !selectingStart && allowEndOfDay,
            minuteStep = minuteStep,
            onDismiss = { target = 0 },
            onSelect = { value ->
                target = 0
                if (selectingStart) onChange(value, end) else onChange(start ?: 0, value)
            }
        )
    }
}

@Composable
private fun ZenTimeWheel(
    title: String,
    initial: Int,
    allowEndOfDay: Boolean,
    minuteStep: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val hours = remember(allowEndOfDay) { (0..if (allowEndOfDay) 24 else 23).toList() }
    val minutes = remember(minuteStep, initial) { ((0..59 step minuteStep).toList() + initial % 60).distinct().sorted() }
    val hourState = rememberLazyListState((initial / 60).coerceAtMost(hours.lastIndex))
    val minuteState = rememberLazyListState(minutes.indexOf(initial % 60))
    val hour by remember(hourState) { derivedStateOf { hours[hourState.firstVisibleItemIndex] } }
    val minute by remember(minuteState) { derivedStateOf { minutes[minuteState.firstVisibleItemIndex] } }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WheelColumn(hours, hourState, Modifier.weight(1f), "zen_hours")
                    Text(":")
                    if (hour == 24) {
                        Box(Modifier.weight(1f).height(144.dp), contentAlignment = Alignment.Center) {
                            Text("00", style = MaterialTheme.typography.displayMedium)
                        }
                    } else {
                        WheelColumn(minutes, minuteState, Modifier.weight(1f), "zen_minutes")
                    }
                }
                Button(
                    onClick = { onSelect(if (hour == 24) 1440 else hour * 60 + minute) },
                    enabled = !hourState.isScrollInProgress && !minuteState.isScrollInProgress,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small
                ) { Text(stringResource(R.string.zen_confirm_time)) }
            }
        }
    }
}

@Composable
private fun WheelColumn(values: List<Int>, state: androidx.compose.foundation.lazy.LazyListState, modifier: Modifier, tag: String) {
    val scope = rememberCoroutineScope()
    val selected by remember(state) { derivedStateOf { state.firstVisibleItemIndex } }
    Box(modifier.height(144.dp)) {
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(48.dp).clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small))
        LazyColumn(
            Modifier.fillMaxWidth().testTag(tag),
            state = state,
            contentPadding = PaddingValues(vertical = 48.dp),
            flingBehavior = rememberSnapFlingBehavior(state)
        ) {
            itemsIndexed(values) { index, value ->
                Box(
                    Modifier.fillMaxWidth().height(48.dp)
                        .selectable(index == selected, role = Role.RadioButton) {
                            scope.launch { state.scrollToItem(index) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(value.toString().padStart(2, '0'),
                        style = if (index == selected) MaterialTheme.typography.displayMedium else ZenTime,
                        color = if (index == selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
