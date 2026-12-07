package com.example.murekkep.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.murekkep.ui.components.StitchAddButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.StudyRecordEntity
import com.example.murekkep.data.database.StudyRecordEntry
import com.example.murekkep.data.database.SubjectSummary
import com.example.murekkep.logic.MILLIS_PER_DAY
import com.example.murekkep.logic.isStudyRecordEditable
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.StudyDatePicker
import com.example.murekkep.ui.components.formatStudyDate
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.ui.theme.subjectColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val RecordsLocale = Locale.forLanguageTag("tr-TR")

@Composable
internal fun StudyRecordsScreen(
    state: RecordsDayState,
    now: Long,
    notice: Int?,
    canUndo: Boolean,
    onDayChange: (Long) -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (StudyRecordEntry) -> Unit,
    onDelete: (Int) -> Unit,
    onUndo: () -> Unit
) {
    val today = localStudyDay(now)
    val canAdd = state is RecordsDayState.Ready && state.day == today && state.subjects.isNotEmpty()
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            PaperPanel(Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RecordAction(R.drawable.ic_back, stringResource(R.string.records_previous_day)) { onDayChange(state.day - 1) }
                    Text(
                        remember(state.day) { formatStudyDate(state.day) },
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge
                    )
                    RecordAction(R.drawable.ic_chevron_forward, stringResource(R.string.records_next_day), enabled = state.day < today) {
                        onDayChange(state.day + 1)
                    }
                    RecordAction(R.drawable.ic_schedule, stringResource(R.string.records_choose_date)) { calendarOpen = true }
                }
            }
            when (state) {
                is RecordsDayState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is RecordsDayState.Error -> Column(Modifier.padding(vertical = 12.dp)) {
                    Text(stringResource(R.string.records_load_error))
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
                is RecordsDayState.Ready -> {
                    DailyTotals(state.records)
                    if (state.records.isEmpty()) {
                        Text(
                            stringResource(if (state.day == today && !canAdd) R.string.records_no_subjects else R.string.records_empty),
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        itemsIndexed(state.records, key = { _, entry -> entry.record.id }) { index, entry ->
                            val top = if (index == 0) 8.dp else 0.dp
                            val bottom = if (index == state.records.lastIndex) 8.dp else 0.dp
                            val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
                            Column(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)) {
                                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                                    StudyRecordCard(entry, now, onEdit, onDelete)
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canAdd) {
                val addLabel = stringResource(R.string.records_add)
                StitchAddButton(addLabel, onAdd)
            }
            if (canUndo) {
                Snackbar(action = {
                    TextButton(
                        onClick = onUndo,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.inverseOnSurface)
                    ) { Text(stringResource(R.string.records_undo)) }
                }) { Text(stringResource(R.string.records_deleted)) }
            } else if (notice != null) {
                Snackbar { Text(stringResource(notice)) }
            }
        }
    }
    if (calendarOpen) {
        StudyDatePicker(state.day, today, onSelect = {
            calendarOpen = false
            onDayChange(it)
        }, onDismiss = { calendarOpen = false })
    }
}


@Composable
private fun DailyTotals(records: List<StudyRecordEntry>) {
    val questions = records.sumOf { it.record.questionCount?.toLong() ?: 0L }
    val minutes = records.sumOf { it.record.studyMinutes?.toLong() ?: 0L }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DailyTotal(R.string.records_total_questions, questions, Modifier.weight(1f))
        DailyTotal(R.string.records_total_minutes, minutes, Modifier.weight(1f))
    }
}

@Composable
private fun DailyTotal(label: Int, total: Long, modifier: Modifier) {
    PaperPanel(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
            Text(total.toString(), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun StudyRecordCard(
    entry: StudyRecordEntry,
    now: Long,
    onEdit: (StudyRecordEntry) -> Unit,
    onDelete: (Int) -> Unit
) {
    val record = entry.record
    val editable = isStudyRecordEditable(record.createdAt, now)
    Column(Modifier.padding(start = 12.dp, end = 4.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(5.dp).height(24.dp).background(subjectColor(entry.subjectColorKey), RoundedCornerShape(3.dp)))
                Text(
                    entry.subjectName,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (editable) {
                    RecordAction(R.drawable.ic_edit, stringResource(R.string.records_edit_subject, entry.subjectName)) { onEdit(entry) }
                } else {
                    Icon(
                        painterResource(R.drawable.ic_lock),
                        contentDescription = stringResource(R.string.records_edit_locked),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RecordAction(R.drawable.ic_delete, stringResource(R.string.records_delete_subject, entry.subjectName)) { onDelete(record.id) }
            }
            val measures = listOfNotNull(
                record.questionCount?.let { stringResource(R.string.records_question_count, it) },
                record.studyMinutes?.let { stringResource(R.string.records_minute_count, it) }
            )
            val time = remember(record.createdAt, TimeZone.getDefault().id) {
                SimpleDateFormat("HH:mm", RecordsLocale).format(Date(record.createdAt))
            }
            Text((measures + time).joinToString(" · "), modifier = Modifier.padding(start = 13.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            record.topic?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
            record.note?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
    }
}

@Composable
private fun RecordAction(icon: Int, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(painterResource(icon), contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


@PreviewLightDark
@Composable
private fun StudyRecordsPreview() {
    val day = 20793L
    val now = day * MILLIS_PER_DAY + 12 * 3_600_000
    MurekkepTheme {
        StudyRecordsScreen(
            RecordsDayState.Ready(
                day,
                listOf(StudyRecordEntry(StudyRecordEntity(1, 1, day, now - 1000, 30, 45, "Türev", null), "Matematik", 1)),
                listOf(SubjectSummary(1, "Matematik", 1, true, false))
            ),
            now, null, false, {}, {}, {}, {}, {}, {}
        )
    }
}
