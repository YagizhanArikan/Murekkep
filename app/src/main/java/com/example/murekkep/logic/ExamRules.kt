package com.example.murekkep.logic

import com.example.murekkep.data.preferences.EducationLevel
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal enum class ExamType {
    LGS, TYT, AYT, YDT, KPSS_ORTAOGRETIM, KPSS_ONLISANS, KPSS_LISANS, MEB_AGS, ALES, YDS, DGS, MSU, TUS, DUS
}

internal data class OfficialExam(
    val id: String,
    val type: ExamType,
    val title: String,
    val publishedDay: Long?,
    val startsAt: Long?,
    val source: String
)

internal data class OfficialExamOrder(
    val next: OfficialExam?,
    val upcoming: List<OfficialExam>,
    val undated: List<OfficialExam>,
    val finished: List<OfficialExam>
)

internal data class ExamCountdown(val days: Long, val hours: Int, val minutes: Int, val seconds: Int) {
    val minutesWithinDay: Int get() = hours * 60 + minutes
}

internal val TurkeyTimeZone: TimeZone get() = TimeZone.getTimeZone("Europe/Istanbul")

internal fun examCountdown(startsAt: Long, now: Long): ExamCountdown {
    val millis = (startsAt - now).coerceAtLeast(0)
    val totalSeconds = millis / 1000 + if (millis % 1000 > 0) 1 else 0
    return ExamCountdown(
        totalSeconds / 86_400,
        (totalSeconds / 3_600 % 24).toInt(),
        (totalSeconds / 60 % 60).toInt(),
        (totalSeconds % 60).toInt()
    )
}

internal fun orderOfficialExams(exams: List<OfficialExam>, education: EducationLevel?, now: Long): OfficialExamOrder {
    val today = localStudyDay(now, TurkeyTimeZone)
    val (dated, undated) = exams.partition { it.publishedDay != null }
    val (finished, upcoming) = dated.partition { exam ->
        val instant = exam.startsAt
        if (instant != null) instant <= now else requireNotNull(exam.publishedDay) < today
    }
    val chronological = compareBy<OfficialExam> { it.publishedDay }
        .thenBy { it.startsAt ?: Long.MAX_VALUE }.thenBy { it.title }
    val next = upcoming.minWithOrNull(chronological)
    val relevance = compareBy<OfficialExam> { educationRank(it.type, education) }
    return OfficialExamOrder(
        next = next,
        upcoming = upcoming.filterNot { it.id == next?.id }.sortedWith(relevance.then(chronological)),
        undated = undated.sortedWith(relevance.thenBy { it.title }),
        finished = finished.sortedWith(chronological.reversed())
    )
}

private fun educationRank(type: ExamType, education: EducationLevel?): Int {
    val grade = education?.grade
    val relevant = when {
        grade != null && grade <= 8 -> setOf(ExamType.LGS)
        grade != null || education == EducationLevel.GRADUATE ->
            setOf(ExamType.TYT, ExamType.AYT, ExamType.YDT, ExamType.MSU, ExamType.KPSS_ORTAOGRETIM)
        education == EducationLevel.UNIVERSITY -> setOf(
            ExamType.KPSS_LISANS, ExamType.KPSS_ONLISANS, ExamType.MEB_AGS, ExamType.ALES,
            ExamType.YDS, ExamType.DGS, ExamType.TUS, ExamType.DUS
        )
        else -> emptySet()
    }
    return if (type in relevant) 0 else 1
}

internal fun parseExamDay(text: String): Long? {
    if (!text.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return null
    return parseExamDate(text, "yyyy-MM-dd")?.let { Math.floorDiv(it, MILLIS_PER_DAY) }
}

internal fun parseOfficialStart(text: String): Long? {
    if (!text.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}[+-]\\d{2}:\\d{2}"))) return null
    return parseExamDate(text, "yyyy-MM-dd'T'HH:mm:ssXXX")
}

private fun parseExamDate(text: String, pattern: String): Long? {
    val position = ParsePosition(0)
    val date = SimpleDateFormat(pattern, Locale.ROOT).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }.parse(text, position)
    return date?.time?.takeIf { position.index == text.length }
}

internal fun customExamStart(day: Long, time: String, zone: TimeZone = TimeZone.getDefault()): Long? {
    val minute = parseScheduleTime(time)?.takeIf { it in 0 until 1440 } ?: return null
    val utcDate = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = day * MILLIS_PER_DAY }
    return try {
        Calendar.getInstance(zone).apply {
            clear()
            isLenient = false
            set(utcDate.get(Calendar.YEAR), utcDate.get(Calendar.MONTH), utcDate.get(Calendar.DAY_OF_MONTH), minute / 60, minute % 60)
        }.timeInMillis
    } catch (_: IllegalArgumentException) {
        null
    }
}

internal fun examDayCountdownTarget(day: Long): Long? = customExamStart(day, "00:00", TurkeyTimeZone)

internal fun formatExamCardDate(instant: Long, zone: TimeZone, includeTime: Boolean): String =
    SimpleDateFormat(if (includeTime) "d MMM yyyy · HH:mm" else "d MMM yyyy", Locale.forLanguageTag("tr-TR"))
        .apply { timeZone = zone }.format(Date(instant))

internal fun formatExamDateTime(startsAt: Long, zone: TimeZone, includeDate: Boolean = true): String =
    SimpleDateFormat(if (includeDate) "d MMMM yyyy · HH:mm" else "HH:mm", Locale.forLanguageTag("tr-TR"))
        .apply { timeZone = zone }.format(Date(startsAt))
