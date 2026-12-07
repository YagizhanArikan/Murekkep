package com.example.murekkep.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import com.example.murekkep.ui.components.StitchAddButton
import androidx.compose.foundation.border
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.ScheduleBlockEntity
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.logic.MINUTES_PER_HOUR
import com.example.murekkep.logic.formatScheduleTime
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.theme.ZenTime
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.ui.theme.subjectColor
import java.util.Calendar

private val HourHeight = 72.dp
private val GridTop = 10.dp
private const val MINUTES_FOR_FULL_TOUCH_TARGET = 40

@Composable
internal fun WeeklyScheduleScreen(
    state: ScheduleUiState,
    onRetry: () -> Unit,
    onAdd: (Int) -> Unit,
    onEdit: (ScheduledBlock) -> Unit
) {
    var day by rememberSaveable { mutableIntStateOf(todayInScheduleWeek()) }
    val days = stringArrayResource(R.array.schedule_days)
    Column(Modifier.fillMaxSize()) {
        DaySelector(day, days) { day = it }
        when (state) {
            ScheduleUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            ScheduleUiState.Error -> Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.schedule_load_error))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            is ScheduleUiState.Ready -> ScheduleDay(
                day = day,
                dayLabel = days[day - 1],
                blocks = state.blocks.filter { it.block.dayOfWeek == day },
                canAdd = state.activeSubjects.isNotEmpty(),
                onAdd = { onAdd(day) },
                onEdit = onEdit
            )
        }
    }
}

@Composable
private fun DaySelector(day: Int, days: Array<String>, onSelect: (Int) -> Unit) {
    val shortDays = stringArrayResource(R.array.schedule_days_short)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tabWidth = maxOf(48.dp, maxWidth / days.size)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()) {
            for (index in days.indices) {
                val selected = day == index + 1
                val label = days[index]
                Box(
                    modifier = Modifier.width(tabWidth).height(52.dp)
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                        .selectable(selected, role = Role.Tab, onClick = { onSelect(index + 1) })
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center
                ) {
                    Text(shortDays[index], style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ScheduleDay(
    day: Int,
    dayLabel: String,
    blocks: List<ScheduledBlock>,
    canAdd: Boolean,
    onAdd: () -> Unit,
    onEdit: (ScheduledBlock) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth()) {
            Text(
                dayLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium
            )
            if (blocks.isEmpty()) {
                PaperPanel(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        stringResource(if (canAdd) R.string.schedule_empty_day else R.string.schedule_no_subjects),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                key(day) { ScheduleTimeline(blocks, onEdit) }
            }
        }
        if (canAdd) {
            val addLabel = stringResource(R.string.schedule_add)
            StitchAddButton(addLabel, onAdd, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun ScheduleTimeline(blocks: List<ScheduledBlock>, onEdit: (ScheduledBlock) -> Unit) {
    val firstHour = (blocks.minOf { it.block.startMinute } / MINUTES_PER_HOUR - 1).coerceAtLeast(0)
    val lastHour = ((blocks.maxOf { it.block.endMinute } + MINUTES_PER_HOUR - 1) /
        MINUTES_PER_HOUR + 1).coerceAtMost(24)
    val gridHeight = HourHeight * (lastHour - firstHour)
    val gutter = 60.dp
    val shortBlocks = blocks.filter { it.block.endMinute - it.block.startMinute < MINUTES_FOR_FULL_TOUCH_TARGET }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        if (shortBlocks.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                Text(stringResource(R.string.schedule_short_blocks), style = MaterialTheme.typography.labelLarge)
                for (scheduled in shortBlocks) {
                    val block = scheduled.block
                    val time = "${formatScheduleTime(block.startMinute)}–${formatScheduleTime(block.endMinute)}"
                    Text(
                        "${scheduled.subjectName} · $time",
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClick = { onEdit(scheduled) })
                            .padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(gridHeight + 24.dp).padding(horizontal = 12.dp)) {
            for (hour in firstHour..lastHour) {
                val hourTop = HourHeight * (hour - firstHour)
                Text(
                    formatScheduleTime(hour * MINUTES_PER_HOUR),
                    modifier = Modifier.offset(y = hourTop).width(gutter),
                    style = ZenTime,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth().offset(y = hourTop + GridTop).padding(start = gutter),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
            for (scheduled in blocks) {
                val block = scheduled.block
                val minutes = block.endMinute - block.startMinute
                val top = HourHeight * ((block.startMinute - firstHour * MINUTES_PER_HOUR).toFloat() / MINUTES_PER_HOUR)
                val height = HourHeight * (minutes.toFloat() / MINUTES_PER_HOUR)
                ScheduleTimelineBlock(
                    scheduled = scheduled,
                    modifier = Modifier.fillMaxWidth().offset(y = top + GridTop).height(height)
                        .padding(start = gutter),
                    showTitle = minutes >= 25,
                    showDetails = minutes >= 40,
                    onClick = { onEdit(scheduled) }
                )
            }
        }
    }
}

@Composable
private fun ScheduleTimelineBlock(
    scheduled: ScheduledBlock,
    modifier: Modifier,
    showTitle: Boolean,
    showDetails: Boolean,
    onClick: () -> Unit
) {
    val block = scheduled.block
    val background = subjectColor(scheduled.subjectColorKey)
    val foreground = if (background.luminance() < 0.18f) Color.White else Color.Black
    val time = "${formatScheduleTime(block.startMinute)}–${formatScheduleTime(block.endMinute)}"
    val questions = block.questionTarget?.let { stringResource(R.string.schedule_question_count, it) }
    val details = listOfNotNull(time, questions, block.note).joinToString(" · ")
    val label = "${scheduled.subjectName}, $details"
    Column(
        modifier.clip(MaterialTheme.shapes.small).background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        if (showTitle) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(
                    scheduled.subjectName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showDetails) Text(time, style = ZenTime, color = foreground)
            }
        }
        val extra = listOfNotNull(questions, block.note).joinToString(" · ")
        if (showDetails && extra.isNotEmpty()) {
            Text(extra, style = MaterialTheme.typography.bodySmall, color = foreground,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun todayInScheduleWeek(): Int =
    (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1

@PreviewLightDark
@Composable
private fun ScheduleTimelinePreview() {
    MurekkepTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            val day = todayInScheduleWeek()
            WeeklyScheduleScreen(
                state = ScheduleUiState.Ready(
                    blocks = listOf(
                        ScheduledBlock(ScheduleBlockEntity(1, 1, day, 540, 600, 20, null), "Matematik", 1),
                        ScheduledBlock(ScheduleBlockEntity(2, 3, day, 630, 675, null, null), "Fizik", 3)
                    ),
                    activeSubjects = listOf(SubjectSummary(1, "Matematik", 1, true, false))
                ),
                onRetry = {},
                onAdd = {},
                onEdit = {}
            )
        }
    }
}
