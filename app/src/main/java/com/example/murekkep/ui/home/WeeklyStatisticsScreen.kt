package com.example.murekkep.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.logic.WeekStatistics
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.PaperSectionTitle
import com.example.murekkep.ui.components.formatStudyDate

@Composable
internal fun HomeWeekOverview(week: WeekStatistics, selectedDate: Long) {
    var metric by rememberSaveable { mutableStateOf(StatisticsMetric.QUESTIONS) }
    PaperPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperSectionTitle(stringResource(R.string.stats_weekly_title))
            Text(
                stringResource(R.string.home_week_range,
                    formatStudyDate(week.days.first().day, includeWeekday = false),
                    formatStudyDate(week.days.last().day, includeWeekday = false)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MetricSelector(metric) { metric = it }
            WeeklyChart(week, metric, selectedDate)
            Text(
                stringResource(R.string.home_week_total,
                    stringResource(R.string.stats_amount, metric.value(week.actual), stringResource(metric.unit))),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun MetricSelector(metric: StatisticsMetric, onSelect: (StatisticsMetric) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (option in StatisticsMetric.entries) {
            val selected = option == metric
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(MaterialTheme.shapes.small)
                    .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(option.toggleLabel), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun WeeklyChart(week: WeekStatistics, metric: StatisticsMetric, selectedDate: Long) {
    var selectedDay by rememberSaveable(selectedDate) {
        mutableIntStateOf(week.days.indexOfFirst { it.day == selectedDate }.coerceAtLeast(0))
    }
    val largest = week.days.maxOf { metric.value(it.actual) }.coerceAtLeast(1)
    val shortDays = stringArrayResource(R.array.schedule_days_short)
    val days = stringArrayResource(R.array.schedule_days)
    val unit = stringResource(metric.unit)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.Bottom) {
            week.days.forEachIndexed { index, day ->
                val actual = metric.value(day.actual)
                val target = metric.value(day.target)
                val label = stringResource(R.string.stats_chart_values, days[index], actual, target, unit)
                val selected = index == selectedDay
                Column(
                    modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.extraSmall)
                        .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .selectable(selected, role = Role.Tab, onClick = { selectedDay = index })
                        .semantics { contentDescription = label }
                        .padding(horizontal = 3.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.BottomCenter) {
                        ChartBar(actual, largest,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            Modifier.fillMaxWidth())
                    }
                    Text(shortDays[index], style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        val focused = week.days[selectedDay]
        Text(
            stringResource(
                R.string.stats_chart_values, days[selectedDay],
                metric.value(focused.actual), metric.value(focused.target), unit
            ),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ChartBar(value: Long, maximum: Long, color: Color, modifier: Modifier) {
    val height = if (value == 0L) 0.dp else (100f * value / maximum).coerceAtLeast(2f).dp
    Box(modifier.height(height).clip(MaterialTheme.shapes.extraSmall).background(color))
}
