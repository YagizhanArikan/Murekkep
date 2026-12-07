package com.example.murekkep.notification

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderWindowTest {
    @Test
    fun windowIncludesStartAndExcludesEnd() {
        assertFalse(reminderWindowContains(480, 1200, 479))
        assertTrue(reminderWindowContains(480, 1200, 480))
        assertFalse(reminderWindowContains(480, 1200, 1200))
    }

    @Test
    fun overnightAndAllDayWindowsUseLocalMinutes() {
        assertTrue(reminderWindowContains(1200, 480, 0))
        assertFalse(reminderWindowContains(1200, 480, 720))
        assertTrue(reminderWindowContains(480, 480, 720))
    }
}
