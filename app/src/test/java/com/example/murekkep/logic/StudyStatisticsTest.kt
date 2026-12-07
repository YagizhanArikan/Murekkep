package com.example.murekkep.logic

import com.example.murekkep.data.database.ScheduleBlockEntity
import com.example.murekkep.data.database.ScheduledBlock
import com.example.murekkep.data.database.StudyRecordEntity
import com.example.murekkep.data.database.StudyRecordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyStatisticsTest {
    @Test
    fun combinesAllSubjectsBeforeCappingEachDailyMetric() {
        val monday = mondayOf(0)
        val week = calculateWeek(
            monday, monday,
            listOf(
                block(1, 1, 540, 570, 30),
                block(1, 1, 570, 615, 20),
                block(2, 1, 615, 660, 50),
                block(3, 1, 660, 705, null)
            ),
            listOf(
                record(1, monday, 70, 30),
                record(1, monday, 20, 30),
                record(2, monday, 10, 60),
                record(3, monday, 7, null),
                record(4, monday, 25, 10)
            )
        )
        val daily = week.days.first()
        assertEquals(WorkTotals(132, 130), daily.actual)
        assertEquals(WorkTotals(100, 165), daily.target)
        assertEquals(WorkTotals(100, 130), daily.credited)
        assertEquals(daily.credited, week.credited)
        assertEquals(listOf("Ders 4"), daily.unplanned.map { it.name })
        assertEquals(WorkTotals(50, 75), daily.planned.first().target)
        assertEquals(WorkTotals(90, 60), daily.planned.first().actual)
    }

    @Test
    fun reachesTheFullDailyGoalWithWorkRecordedUnderDifferentSubjects() {
        val monday = mondayOf(20_001)
        val week = calculateWeek(
            monday, monday,
            listOf(block(1, 1, 540, 600, 25), block(2, 1, 600, 660, 25)),
            listOf(record(1, monday, 40, 90), record(3, monday, 10, 30))
        )

        val day = week.days.first()
        assertEquals(WorkTotals(50, 120), day.target)
        assertEquals(day.target, day.actual)
        assertEquals(day.target, day.credited)
        assertEquals(week.targetToDate, week.credited)
    }

    @Test
    fun weeklyDenominatorsSeparateFutureGoalsAndCapEachDay() {
        val monday = mondayOf(20_001)
        val blocks = listOf(
            block(1, 1, 540, 600, 10),
            block(1, 2, 540, 600, 10),
            block(1, 5, 540, 600, 10)
        )
        val records = listOf(record(1, monday, 20, 120), record(1, monday + 4, 10, 60))
        val current = calculateWeek(monday, monday + 1, blocks, records)

        assertEquals(2, current.elapsedDays)
        assertEquals(WorkTotals(20, 120), current.actual)
        assertEquals(WorkTotals(30, 180), current.target)
        assertEquals(WorkTotals(20, 120), current.targetToDate)
        assertEquals(WorkTotals(10, 60), current.credited)
        assertEquals(WorkTotals(), current.days[4].actual)

        val past = calculateWeek(monday, monday + 12, blocks, records)
        assertEquals(7, past.elapsedDays)
        assertEquals(past.target, past.targetToDate)
        assertEquals(WorkTotals(20, 120), past.credited)
    }

    @Test
    fun unplannedDaysKeepActualTotalsAndWeeklyBoundariesHandleEpochDays() {
        assertEquals(4, weekdayIndex(0))
        assertEquals(-3L, mondayOf(0))
        assertEquals(7, weekdayIndex(3))
        assertEquals(4L, mondayOf(4))

        val week = calculateWeek(4, 11, emptyList(), listOf(record(1, 4, null, 30), record(2, 10, 22, null)))
        assertEquals(WorkTotals(22, 30), week.actual)
        assertEquals(WorkTotals(), week.target)
        assertEquals(WorkTotals(), week.targetToDate)
        assertEquals(WorkTotals(), week.credited)
        assertTrue(week.days.all { it.planned.isEmpty() })
    }

    private fun block(id: Int, weekday: Int, start: Int, end: Int, questions: Int?) =
        ScheduledBlock(
            ScheduleBlockEntity(subjectId = id, dayOfWeek = weekday, startMinute = start,
                endMinute = end, questionTarget = questions, note = null),
            "Ders $id", id
        )

    private fun record(id: Int, day: Long, questions: Int?, minutes: Int?) =
        StudyRecordEntry(
            StudyRecordEntity(subjectId = id, studyDate = day, createdAt = 0,
                questionCount = questions, studyMinutes = minutes, topic = null, note = null),
            "Ders $id", id
        )
}
