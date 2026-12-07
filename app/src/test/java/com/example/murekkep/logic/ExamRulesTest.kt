package com.example.murekkep.logic

import com.example.murekkep.data.preferences.EducationLevel
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExamRulesTest {
    @Test
    fun officialStartUsesItsOffsetAndCountdownNeverTurnsNegative() {
        val start = requireNotNull(parseOfficialStart("2027-06-19T10:15:00+03:00"))
        assertEquals(parseOfficialStart("2027-06-19T07:15:00+00:00"), start)
        assertEquals("19 Haziran 2027 · 10:15", formatExamDateTime(start, TurkeyTimeZone))
        val remaining = examCountdown(start, start - 93_784_000)
        assertEquals(ExamCountdown(1, 2, 3, 4), remaining)
        assertEquals(123, remaining.minutesWithinDay)
        assertEquals(ExamCountdown(0, 0, 0, 1), examCountdown(start, start - 1))
        assertEquals(ExamCountdown(0, 0, 0, 0), examCountdown(start, start + 1))
        assertNull(parseOfficialStart("2027-06-19T10:15:00"))
        assertNull(parseExamDay("2027-02-30"))
    }

    @Test
    fun educationReordersUpcomingWithoutHidingTheClosestOfficialExam() {
        val now = requireNotNull(parseOfficialStart("2026-12-06T12:00:00+03:00"))
        val msu = dayOnly("msu", ExamType.MSU, "2027-03-20")
        val ales = dayOnly("ales", ExamType.ALES, "2027-04-18")
        val lgs = dayOnly("lgs", ExamType.LGS, "2027-06-13")
        val awaiting = OfficialExam("pending", ExamType.KPSS_ONLISANS, "KPSS", null, null, "https://www.osym.gov.tr")
        val past = dayOnly("past", ExamType.TYT, "2026-06-20")
        val exams = listOf(msu, ales, lgs, awaiting, past)

        val school = orderOfficialExams(exams, EducationLevel.GRADE_8, now)
        val university = orderOfficialExams(exams, EducationLevel.UNIVERSITY, now)
        assertEquals(msu, school.next)
        assertEquals(msu, university.next)
        assertEquals(listOf(lgs, ales), school.upcoming)
        assertEquals(listOf(ales, lgs), university.upcoming)
        assertEquals(listOf(awaiting), school.undated)
        assertEquals(listOf(past), school.finished)
    }

    @Test
    fun dateOnlyExamIsNotFinishedUntilItsLocalCalendarDayPasses() {
        val dateOnly = dayOnly("lgs", ExamType.LGS, "2027-06-13")
        assertEquals(parseOfficialStart("2027-06-13T00:00:00+03:00"), examDayCountdownTarget(requireNotNull(dateOnly.publishedDay)))
        val endOfDay = requireNotNull(parseOfficialStart("2027-06-13T23:59:59+03:00"))
        assertEquals(dateOnly, orderOfficialExams(listOf(dateOnly), null, endOfDay).next)
        val nextDay = orderOfficialExams(listOf(dateOnly), null, endOfDay + 1_000)
        assertNull(nextDay.next)
        assertEquals(listOf(dateOnly), nextDay.finished)
    }

    @Test
    fun customTimeIsConvertedOnceInItsDeviceZoneAndRejectsInvalidTimes() {
        val day = requireNotNull(parseExamDay("2027-06-19"))
        val zone = TimeZone.getTimeZone("Europe/Berlin")
        val start = requireNotNull(customExamStart(day, "10:15", zone))
        assertEquals(parseOfficialStart("2027-06-19T10:15:00+02:00"), start)
        assertEquals("11:15", formatExamDateTime(start, TurkeyTimeZone, includeDate = false))
        assertNull(customExamStart(day, "24:00", zone))
        val springChange = requireNotNull(parseExamDay("2027-03-14"))
        assertNull(customExamStart(springChange, "02:30", TimeZone.getTimeZone("America/New_York")))
    }

    private fun dayOnly(id: String, type: ExamType, date: String) =
        OfficialExam(id, type, id, parseExamDay(date), null, "https://www.osym.gov.tr")
}
