package com.example.murekkep.logic

import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.database.StudyRecordEntry
import java.util.TimeZone

internal data class WorkTotals(val questions: Long = 0, val minutes: Long = 0) {
    operator fun plus(other: WorkTotals) = WorkTotals(questions + other.questions, minutes + other.minutes)
    fun limitedTo(target: WorkTotals) =
        WorkTotals(minOf(questions, target.questions), minOf(minutes, target.minutes))
}

internal data class SubjectProgress(
    val name: String,
    val colorKey: Int,
    val target: WorkTotals,
    val actual: WorkTotals
)

internal data class DayStatistics(
    val day: Long,
    val planned: List<SubjectProgress>,
    val unplanned: List<SubjectProgress>,
    val scheduledBlocks: List<ScheduledBlock>
) {
    val target = planned.fold(WorkTotals()) { sum, subject -> sum + subject.target }
    val actual = (planned + unplanned).fold(WorkTotals()) { sum, subject -> sum + subject.actual }
    val credited = actual.limitedTo(target)
}

internal data class WeekStatistics(
    val days: List<DayStatistics>,
    val elapsedDays: Int,
    val actual: WorkTotals,
    val target: WorkTotals,
    val targetToDate: WorkTotals,
    val credited: WorkTotals
)

internal fun weekdayIndex(day: Long): Int = Math.floorMod(day + 3, 7L).toInt() + 1
internal fun mondayOf(day: Long): Long = day - (weekdayIndex(day) - 1)
internal fun localStudyMinute(now: Long, zone: TimeZone = TimeZone.getDefault()): Int =
    (Math.floorMod(now + zone.getOffset(now), MILLIS_PER_DAY) / 60_000L).toInt()

internal fun calculateWeek(
    monday: Long,
    today: Long,
    blocks: List<ScheduledBlock>,
    records: List<StudyRecordEntry>
): WeekStatistics {
    val blocksByWeekday = blocks.groupBy { it.block.dayOfWeek }
    val recordsByDate = records.filter { it.record.studyDate <= today }.groupBy { it.record.studyDate }
    val days = (1..7).map { weekday ->
        val day = monday + weekday - 1
        calculateDay(day, blocksByWeekday[weekday].orEmpty(), recordsByDate[day].orEmpty())
    }
    val elapsed = days.filter { it.day <= today }
    return WeekStatistics(
        days = days,
        elapsedDays = elapsed.size,
        actual = elapsed.fold(WorkTotals()) { sum, day -> sum + day.actual },
        target = days.fold(WorkTotals()) { sum, day -> sum + day.target },
        targetToDate = elapsed.fold(WorkTotals()) { sum, day -> sum + day.target },
        credited = elapsed.fold(WorkTotals()) { sum, day -> sum + day.credited }
    )
}

private fun calculateDay(
    day: Long,
    blocks: List<ScheduledBlock>,
    records: List<StudyRecordEntry>
): DayStatistics {
    val programBySubject = blocks.groupBy { it.block.subjectId }
    val recordsBySubject = records.groupBy { it.record.subjectId }
    val planned = programBySubject.map { (id, entries) ->
        val subject = entries.first()
        val goal = WorkTotals(
            questions = entries.sumOf { it.block.questionTarget?.toLong() ?: 0L },
            minutes = entries.sumOf { (it.block.endMinute - it.block.startMinute).toLong() }
        )
        SubjectProgress(subject.subjectName, subject.subjectColorKey, goal, totalRecords(recordsBySubject[id].orEmpty()))
    }
    val unplanned = recordsBySubject.filterKeys { it !in programBySubject }.values.map { entries ->
        val subject = entries.first()
        SubjectProgress(subject.subjectName, subject.subjectColorKey, WorkTotals(), totalRecords(entries))
    }
    return DayStatistics(day, planned, unplanned, blocks.sortedBy { it.block.startMinute })
}

private fun totalRecords(records: List<StudyRecordEntry>) = WorkTotals(
    questions = records.sumOf { it.record.questionCount?.toLong() ?: 0L },
    minutes = records.sumOf { it.record.studyMinutes?.toLong() ?: 0L }
)
