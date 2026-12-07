package com.example.murekkep.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.ScheduleBlockEntity
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.database.StudyRecordEntity
import com.example.murekkep.data.database.StudyRecordEntry
import com.example.murekkep.logic.DayStatistics
import com.example.murekkep.logic.SubjectProgress
import com.example.murekkep.logic.WorkTotals
import com.example.murekkep.logic.calculateWeek
import com.example.murekkep.logic.formatScheduleTime
import com.example.murekkep.logic.mondayOf
import com.example.murekkep.logic.MILLIS_PER_DAY
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.murekkep.ui.components.MurekkepMark
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.StudyDatePicker
import com.example.murekkep.ui.components.PaperSectionTitle
import com.example.murekkep.ui.components.formatStudyDate
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.ui.theme.subjectColor

internal enum class StatisticsMetric(@get:StringRes val unit: Int, @get:StringRes val toggleLabel: Int) {
    QUESTIONS(R.string.stats_questions_unit, R.string.stats_questions_toggle),
    MINUTES(R.string.stats_minutes_unit, R.string.stats_minutes_toggle);

    fun value(totals: WorkTotals): Long = when (this) {
        QUESTIONS -> totals.questions
        MINUTES -> totals.minutes
    }
}

@Composable
internal fun HomeScreen(
    displayName: String?,
    state: StatisticsState,
    onDayChange: (Long) -> Unit = {},
    onRetry: () -> Unit = {},
    onTimer: () -> Unit = {},
    onRecords: () -> Unit = {},
    onSettings: () -> Unit = {}
) {
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    val day = state.selectedDay
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDayChange(day - 1) }, modifier = Modifier.width(40.dp)) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.records_previous_day), modifier = Modifier.size(18.dp))
            }
            val dateLabel = remember(day) {
                SimpleDateFormat("d MMMM, EEE", Locale.forLanguageTag("tr-TR")).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date(day * MILLIS_PER_DAY))
            }
            val fullDate = remember(day) { formatStudyDate(day) }
            TextButton(
                onClick = { calendarOpen = true },
                modifier = Modifier.semantics { contentDescription = fullDate },
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) { Text(dateLabel, style = MaterialTheme.typography.labelSmall) }
            IconButton(onClick = { onDayChange(day + 1) }, modifier = Modifier.width(40.dp), enabled = day < state.clock.today) {
                Icon(painterResource(R.drawable.ic_chevron_forward), stringResource(R.string.records_next_day), modifier = Modifier.size(18.dp))
            }
            Box(Modifier.weight(1f))
            IconButton(onClick = onSettings) {
                Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MurekkepMark(Modifier.size(56.dp))
            Text(
                text = if (displayName.isNullOrBlank()) stringResource(R.string.home_greeting)
                    else stringResource(R.string.home_greeting_named, displayName),
                modifier = Modifier.weight(1f).testTag("home_greeting").semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        when (state) {
            is StatisticsState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            is StatisticsState.Error -> StatisticsLoadError(onRetry)
            is StatisticsState.Ready -> {
                HomeWeekOverview(state.week, day)
                val daily = state.week.days.first { it.day == day }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DailyMetricCard(
                        title = R.string.stats_question_target, metric = StatisticsMetric.QUESTIONS,
                        day = daily, modifier = Modifier.weight(1f)
                    )
                    DailyMetricCard(
                        title = R.string.home_stitch_duration, metric = StatisticsMetric.MINUTES,
                        day = daily, modifier = Modifier.weight(1f)
                    )
                }
                if (daily.planned.isEmpty()) {
                    Text(stringResource(R.string.stats_no_program), style = MaterialTheme.typography.bodyMedium)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (day == state.clock.today) {
                        val next = daily.scheduledBlocks.firstOrNull { it.block.startMinute >= state.clock.minuteOfDay }
                        HomeTile(
                            R.string.home_stitch_next, next?.subjectName ?: stringResource(R.string.stats_no_next_study),
                            next?.let { "${formatScheduleTime(it.block.startMinute)}–${formatScheduleTime(it.block.endMinute)}" },
                            Modifier.weight(1f), onTimer
                        )
                    }
                    if (daily.unplanned.isNotEmpty()) {
                        val actual = daily.unplanned.fold(WorkTotals()) { total, item -> total + item.actual }
                        HomeTile(
                            R.string.home_stitch_unplanned,
                            daily.unplanned.joinToString { it.name },
                            "${summaryValue(StatisticsMetric.QUESTIONS, actual.questions, 0)} · ${summaryValue(StatisticsMetric.MINUTES, actual.minutes, 0)}",
                            Modifier.weight(1f), onRecords
                        )
                    }
                }
                if (daily.planned.isNotEmpty()) SubjectSection(daily.planned)
            }
        }
    }
    if (calendarOpen) {
        StudyDatePicker(day, state.clock.today, onSelect = {
            calendarOpen = false
            onDayChange(it)
        }, onDismiss = { calendarOpen = false })
    }
}

@Composable
internal fun StatisticsLoadError(onRetry: () -> Unit) {
    Column {
        Text(stringResource(R.string.stats_load_error))
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
private fun DailyMetricCard(@StringRes title: Int, metric: StatisticsMetric, day: DayStatistics, modifier: Modifier) {
    val actual = metric.value(day.actual)
    val target = metric.value(day.target)
    val credited = metric.value(day.credited)
    PaperPanel(modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (target > 0) {
                    val percentage = completion(credited, target)
                    val description = stringResource(R.string.stats_goal_contribution, percentage)
                    Text("%$percentage", Modifier.semantics { contentDescription = description },
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(
                text = when {
                    target == 0L -> summaryValue(metric, actual, target)
                    metric == StatisticsMetric.QUESTIONS -> stringResource(R.string.home_stitch_question_fraction, actual, target)
                    else -> summaryValue(metric, actual, target)
                },
                style = MaterialTheme.typography.titleMedium
            )
            if (target > 0) HomeProgress(credited.toFloat() / target, MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SubjectSection(subjects: List<SubjectProgress>) {
    PaperPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            PaperSectionTitle(stringResource(R.string.zen_today_subjects), Modifier.padding(top = 12.dp, bottom = 4.dp))
            subjects.forEachIndexed { index, subject ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            androidx.compose.runtime.key(subject.name, subject.colorKey) {
                var expanded by rememberSaveable { mutableStateOf(false) }
                val color = subjectColor(subject.colorKey)
                val metric = if (subject.target.questions > 0) StatisticsMetric.QUESTIONS else StatisticsMetric.MINUTES
                val actual = metric.value(subject.actual)
                val target = metric.value(subject.target)
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { expanded = !expanded }
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(MaterialTheme.shapes.extraSmall).background(color))
                            Text(subject.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text(summaryValue(metric, actual, target), style = MaterialTheme.typography.labelLarge)
                        }
                        if (target > 0) HomeProgress(actual.toFloat() / target, color)
                        if (expanded) {
                            Text(
                                summaryValue(StatisticsMetric.QUESTIONS, subject.actual.questions, subject.target.questions) +
                                    " · " + summaryValue(StatisticsMetric.MINUTES, subject.actual.minutes, subject.target.minutes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeProgress(value: Float, color: Color) {
    val progress = value.coerceIn(0f, 1f)
    Box(
        Modifier.fillMaxWidth().height(4.dp).clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceVariant).progressSemantics(progress)
    ) {
        if (progress > 0f) {
            Box(Modifier.fillMaxWidth(progress).height(4.dp).clip(MaterialTheme.shapes.extraSmall).background(color))
        }
    }
}

@Composable
private fun HomeTile(@StringRes title: Int, value: String, detail: String?, modifier: Modifier, onClick: () -> Unit) {
    PaperPanel(modifier) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 86.dp).clickable(onClick = onClick).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleSmall)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun summaryValue(metric: StatisticsMetric, actual: Long, target: Long): String =
    if (target > 0) {
        stringResource(R.string.stats_actual_target, actual, target, stringResource(metric.unit))
    } else {
        stringResource(R.string.stats_amount, actual, stringResource(metric.unit))
    }

internal fun completion(credited: Long, target: Long): Long =
    if (target > 0) credited * 100 / target else 0

@Preview(widthDp = 390, heightDp = 844, name = "Paper Light")
@Preview(widthDp = 390, heightDp = 844, name = "Ink Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeStatisticsPreview() {
    MurekkepTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen("Ada", statisticsPreviewState())
        }
    }
}

internal fun statisticsPreviewState(): StatisticsState.Ready {
    val day = 20_793L
    val monday = mondayOf(day)
    val weekday = (day - monday).toInt() + 1
    val blocks = listOf(
        ScheduledBlock(ScheduleBlockEntity(1, 1, weekday, 1080, 1140, 40, "Türev"), "Matematik", 1),
        ScheduledBlock(ScheduleBlockEntity(2, 3, weekday, 1170, 1215, null, null), "Fizik", 3)
    )
    val records = listOf(
        StudyRecordEntry(StudyRecordEntity(1, 1, day, 0, 45, 20, null, null), "Matematik", 1),
        StudyRecordEntry(StudyRecordEntity(2, 8, day, 0, 10, 15, null, null), "Paragraf", 8)
    )
    return StatisticsState.Ready(day, StatisticsClock(day, 1020), calculateWeek(monday, day, blocks, records))
}
