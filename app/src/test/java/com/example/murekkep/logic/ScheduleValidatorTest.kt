package com.example.murekkep.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleValidatorTest {
    @Test
    fun acceptsFiveMinuteBlocksAndMidnightAsEnd() {
        assertNull(validateScheduleBlock(1, 0, 5, null))
        assertNull(validateScheduleBlock(7, 1435, 1440, 9999))
    }

    @Test
    fun rejectsInvalidDaysTimesAndTargets() {
        assertEquals(ScheduleValidationError.DAY, validateScheduleBlock(0, 0, 5, null))
        assertEquals(ScheduleValidationError.TIME, validateScheduleBlock(1, 30, 30, null))
        assertEquals(ScheduleValidationError.TIME, validateScheduleBlock(1, 1380, 60, null))
        assertEquals(ScheduleValidationError.TIME, validateScheduleBlock(1, 2, 5, null))
        assertEquals(ScheduleValidationError.TIME, validateScheduleBlock(1, 1435, 1445, null))
        assertEquals(ScheduleValidationError.QUESTION_TARGET, validateScheduleBlock(1, 0, 5, 0))
        assertEquals(ScheduleValidationError.QUESTION_TARGET, validateScheduleBlock(1, 0, 5, 10000))
    }

    @Test
    fun parsesAndFormatsTimesWithoutRollingOverMidnight() {
        assertEquals(540, parseScheduleTime("09:00"))
        assertEquals(1440, parseScheduleTime("24:00"))
        assertEquals("24:00", formatScheduleTime(1440))
        assertNull(parseScheduleTime("24:05"))
        assertNull(parseScheduleTime("9:5"))
        assertNull(parseScheduleTime("+9:00"))
        assertNull(parseScheduleTime("abc"))
    }
}
