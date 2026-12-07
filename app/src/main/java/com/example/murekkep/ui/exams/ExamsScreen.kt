package com.example.murekkep.ui.exams

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import com.example.murekkep.ui.components.StitchAddButton
import androidx.compose.foundation.border
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.database.CustomExamEntity
import com.example.murekkep.data.exams.ExamCatalog
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.logic.ExamType
import com.example.murekkep.logic.OfficialExam
import com.example.murekkep.logic.TurkeyTimeZone
import com.example.murekkep.logic.examCountdown
import com.example.murekkep.logic.examDayCountdownTarget
import com.example.murekkep.logic.formatExamCardDate
import com.example.murekkep.logic.localStudyDay
import com.example.murekkep.logic.orderOfficialExams
import com.example.murekkep.logic.parseExamDay
import com.example.murekkep.logic.parseOfficialStart
import com.example.murekkep.ui.components.PaperPanel
import com.example.murekkep.ui.components.PaperSectionTitle
import com.example.murekkep.ui.components.formatStudyDate
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.ui.theme.ZenMono
import java.util.TimeZone

private data class ExamCardData(
    val key: String,
    val title: String,
    val startsAt: Long?,
    val day: Long?,
    val custom: CustomExamEntity? = null
)

private fun OfficialExam.toCard() = ExamCardData("official-$id", title, startsAt, publishedDay)
private fun CustomExamEntity.toCard() = ExamCardData("custom-$id", name, startsAt, localStudyDay(startsAt), this)

@Composable
internal fun ExamsScreen(
    catalog: CatalogState,
    custom: CustomExamsState,
    education: EducationLevel?,
    now: Long,
    onRetryCatalog: () -> Unit,
    onRetryCustom: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (CustomExamEntity) -> Unit,
    onDelete: (CustomExamEntity) -> Unit
) {
    val official = (catalog as? CatalogState.Ready)?.catalog
    val customExams = (custom as? CustomExamsState.Ready)?.exams.orEmpty()
    val order = remember(official, education, now / 1_000) {
        orderOfficialExams(official?.exams.orEmpty(), education, now)
    }
    val (finishedCustom, upcomingCustom) = customExams.partition { it.startsAt <= now }
    val statusRows = remember(order.undated, order.finished) {
        (order.undated.map { it to R.string.exams_date_unknown } +
            order.finished.map { it to R.string.exams_finished }).chunked(2)
    }
    val completedCustom = remember(finishedCustom) { finishedCustom.sortedByDescending { it.startsAt } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (catalog == CatalogState.Loading) {
                item { CircularProgressIndicator() }
            } else if (catalog == CatalogState.Error) {
                item { ExamLoadError(R.string.exams_catalog_error, onRetryCatalog) }
            }
            order.next?.let { next ->
                item(next.id) { ExamCard(next.toCard(), now, false, onEdit, onDelete, highlighted = true) }
            }
            if (custom == CustomExamsState.Error) {
                item { ExamLoadError(R.string.exams_custom_error, onRetryCustom) }
            }
            if (upcomingCustom.isNotEmpty()) {
                item("custom-heading") { PaperSectionTitle(stringResource(R.string.exams_custom_section)) }
                items(upcomingCustom, key = { "active-custom-${it.id}" }) {
                    ExamCard(it.toCard(), now, false, onEdit, onDelete)
                }
            }
            if (order.upcoming.isNotEmpty()) {
                item("official-upcoming") {
                    PaperPanel(Modifier.fillMaxWidth()) {
                        Column {
                            order.upcoming.forEachIndexed { index, exam ->
                                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                ExamCard(exam.toCard(), now, false, onEdit, onDelete, grouped = true)
                            }
                        }
                    }
                }
            }
            items(statusRows, key = { row -> "status-${row.first().first.id}" }) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((exam, status) in row) {
                        PaperPanel(Modifier.weight(1f)) {
                            Column(Modifier.fillMaxWidth()
                                .background(if (status == R.string.exams_finished) MaterialTheme.colorScheme.surfaceVariant
                                    else MaterialTheme.colorScheme.surface)
                                .padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(exam.title, style = MaterialTheme.typography.titleSmall,
                                    color = if (status == R.string.exams_finished) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface)
                                Text(stringResource(status), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                exam.publishedDay?.let {
                                    Text(formatStudyDate(it, includeWeekday = false), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (completedCustom.isNotEmpty()) {
                item("finished-heading") { PaperSectionTitle(stringResource(R.string.exams_finished_section)) }
                items(completedCustom, key = { "custom-finished-${it.id}" }) { exam ->
                    ExamCard(exam.toCard(), now, true, onEdit, onDelete)
                }
            }
            if (official != null) {
                item("catalog-date") {
                    Text(
                        stringResource(R.string.exams_catalog_info, formatStudyDate(official.verifiedDay, includeWeekday = false)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (custom is CustomExamsState.Ready) {
            val add = stringResource(R.string.exams_add)
            StitchAddButton(add, onAdd, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun ExamLoadError(message: Int, retry: () -> Unit) {
    PaperPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(message))
            TextButton(onClick = retry) { Text(stringResource(R.string.retry)) }
        }
    }
}

@Composable
private fun ExamCard(
    exam: ExamCardData,
    now: Long,
    finished: Boolean,
    onEdit: (CustomExamEntity) -> Unit,
    onDelete: (CustomExamEntity) -> Unit,
    highlighted: Boolean = false,
    grouped: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val primaryText = if (finished) colors.onSurfaceVariant else colors.onSurface
    val frame = if (highlighted) Modifier.border(2.dp, colors.primary, MaterialTheme.shapes.small) else Modifier
    val content: @Composable () -> Unit = {
        Column(
            Modifier.background(if (finished) colors.surfaceVariant else Color.Transparent).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val zone = if (exam.custom == null) TurkeyTimeZone else TimeZone.getDefault()
            val startsAt = exam.startsAt
            val day = exam.day
            val dayStart = remember(day) { day?.let(::examDayCountdownTarget) }
            val dateLabel = remember(startsAt, dayStart, zone.id) {
                when {
                    startsAt != null -> formatExamCardDate(startsAt, zone, includeTime = true)
                    dayStart != null -> formatExamCardDate(dayStart, zone, includeTime = false)
                    else -> null
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(exam.title, style = MaterialTheme.typography.titleSmall, color = primaryText,
                    modifier = Modifier.weight(1f))
                if (highlighted) {
                    Text(stringResource(R.string.zen_exam_next), style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimary, modifier = Modifier
                            .background(colors.primary, MaterialTheme.shapes.extraSmall).padding(horizontal = 6.dp, vertical = 3.dp))
                }
                if (!highlighted && dateLabel != null && exam.custom == null) {
                    Text(dateLabel, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End,
                        color = colors.onSurfaceVariant)
                }
                exam.custom?.let { custom ->
                    IconButton(onClick = { onEdit(custom) }) {
                        Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.exams_edit_named, exam.title))
                    }
                    IconButton(onClick = { onDelete(custom) }) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.exams_delete_named, exam.title))
                    }
                }
            }
            if ((exam.custom != null || highlighted) && dateLabel != null) {
                Text(dateLabel, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            when {
                finished -> Text(stringResource(R.string.exams_finished), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                startsAt != null -> CountdownDisplay(startsAt, now)
                dayStart != null && dayStart > now -> {
                    CountdownDisplay(dayStart, now)
                    Text(stringResource(R.string.exams_to_day), style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
                day != null -> Text(stringResource(R.string.exams_today_hour_unknown), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                else -> Text(stringResource(R.string.exams_date_unknown), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
        }
    }
    if (grouped) content() else PaperPanel(Modifier.fillMaxWidth().then(frame), content = content)
}

@Composable
private fun CountdownDisplay(startsAt: Long, now: Long) {
    val time = examCountdown(startsAt, now)
    val fields = listOf(
        time.days to R.string.exams_days,
        time.minutesWithinDay.toLong() to R.string.exams_minutes,
        time.seconds.toLong() to R.string.exams_seconds
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((value, label) in fields) {
            Column(
                Modifier.weight(1f).heightIn(min = 60.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
            ) {
                Text(
                    value.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ZenMono, fontFeatureSettings = "tnum")
                )
                Text(stringResource(label), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, name = "Paper Light")
@Preview(widthDp = 390, heightDp = 844, name = "Ink Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExamsPreview() {
    val day = requireNotNull(parseExamDay("2026-12-06"))
    val now = requireNotNull(parseOfficialStart("2026-05-08T09:00:00+03:00"))
    val tyt = requireNotNull(parseOfficialStart("2026-06-20T10:15:00+03:00"))
    MurekkepTheme {
        ExamsScreen(
            CatalogState.Ready(ExamCatalog(day, listOf(
                OfficialExam("tyt-2026", ExamType.TYT, "2026 YKS – TYT", localStudyDay(tyt, TurkeyTimeZone),
                    tyt, "https://www.osym.gov.tr/universite-adaylarinin-yks-maratonu-hafta-sonu-basliyor"),
                OfficialExam("lgs-2027", ExamType.LGS, "2027 LGS", parseExamDay("2027-06-13"),
                    null, "https://www.meb.gov.tr/lgs-kapsamindaki-merkezi-sinavin-tarihi-belli-oldu//haber/42348/tr")
            ))),
            CustomExamsState.Ready(listOf(CustomExamEntity(1, "Deneme sınavı", now - 3_600_000))),
            EducationLevel.GRADE_12, now, {}, {}, {}, {}, {}
        )
    }
}

