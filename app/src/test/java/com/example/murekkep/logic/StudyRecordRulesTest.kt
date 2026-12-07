package com.example.murekkep.logic

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyRecordRulesTest {
    @Test
    fun acceptsOneMeasurementAndOptionalText() {
        assertEquals(
            StudyRecordValidation.Valid(StudyRecordValues(9999, null, "Türev", null)),
            validateStudyRecord(StudyRecordInput("9999", " ", " Türev ", ""))
        )
        assertEquals(
            StudyRecordValidation.Valid(StudyRecordValues(null, 1440, null, null)),
            validateStudyRecord(StudyRecordInput(studyMinutes = "1440"))
        )
    }

    @Test
    fun rejectsMissingMeasurementsAndInvalidValues() {
        assertEquals(StudyRecordValidation.Invalid(StudyRecordField.MEASUREMENT), validateStudyRecord(StudyRecordInput()))
        assertEquals(StudyRecordValidation.Invalid(StudyRecordField.QUESTIONS), validateStudyRecord(StudyRecordInput("10000")))
        assertEquals(StudyRecordValidation.Invalid(StudyRecordField.QUESTIONS), validateStudyRecord(StudyRecordInput("0")))
        assertEquals(StudyRecordValidation.Invalid(StudyRecordField.MINUTES), validateStudyRecord(StudyRecordInput("1", "1441")))
        assertEquals(StudyRecordValidation.Invalid(StudyRecordField.TOPIC), validateStudyRecord(StudyRecordInput("1", topic = "Ç".repeat(101))))
        assertEquals(StudyRecordValidation.Invalid(StudyRecordField.NOTE), validateStudyRecord(StudyRecordInput("1", note = "Ğ".repeat(501))))
    }

    @Test
    fun editLockStartsAtExactlyThreeHours() {
        val created = 30_000_000L
        assertTrue(isStudyRecordEditable(created, created))
        assertTrue(isStudyRecordEditable(created, created + RECORD_EDIT_WINDOW_MILLIS - 1))
        assertFalse(isStudyRecordEditable(created, created + RECORD_EDIT_WINDOW_MILLIS))
        assertFalse(isStudyRecordEditable(created, created - 1))
    }

    @Test
    fun midnightUsesDeviceZoneWhileEpochDayRemainsStable() {
        val zone = TimeZone.getTimeZone("Europe/Istanbul")
        val day = 20_000L
        val midnight = day * MILLIS_PER_DAY - 3 * 3_600_000L
        assertEquals(day - 1, localStudyDay(midnight - 1, zone))
        assertEquals(day, localStudyDay(midnight, zone))
        assertEquals(day - 1, localStudyDay(midnight, TimeZone.getTimeZone("UTC")))
        assertEquals(-1L, localStudyDay(-1L, TimeZone.getTimeZone("UTC")))
    }
}
