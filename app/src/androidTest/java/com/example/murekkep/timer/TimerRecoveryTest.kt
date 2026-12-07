package com.example.murekkep.timer

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimerRecoveryTest {
    @Test
    fun restoresUnexpiredMonotonicDeadlineOnlyOnTheSameBoot() {
        val saved = JSONObject()
            .put("mode", "COUNTDOWN")
            .put("boot", 12)
            .put("settings", JSONObject().put("countdown", 9).put("interval", 1))
            .put("session", JSONObject()
                .put("token", "started")
                .put("phase", "COUNTDOWN")
                .put("status", "RUNNING")
                .put("duration", 540_000L)
                .put("deadline", 630_000L)
                .put("nextAlert", 360_000L))
        val restored = readSnapshot(saved, 12)
        assertEquals(TimerMode.COUNTDOWN, restored.mode)
        assertEquals(9, restored.settings.countdownMinutes)
        assertEquals(330_000L, restored.session?.remaining(300_000))
        assertEquals(630_000L, restored.session?.nextWake())
        assertNull(advanceTimer(restored, 360_000L, "legacy alert").signal)
        assertEquals(TimerSignal.FINISH, advanceTimer(restored, 630_000L, "done").signal)
        assertNull(readSnapshot(saved, 13).session)
        assertNull(readSnapshot(saved, null).session)
        assertEquals(9, readSnapshot(saved, 13).settings.countdownMinutes)
    }

    @Test
    fun restoresPausedRemainingWithoutChargingElapsedTime() {
        val saved = JSONObject()
            .put("boot", 3)
            .put("session", JSONObject()
                .put("token", "paused")
                .put("phase", "FOCUS")
                .put("status", "PAUSED")
                .put("duration", 1_500_000L)
                .put("remaining", 1_200_000L))
        assertEquals(1_200_000L, readSnapshot(saved, 3).session?.remaining(50_000_000L))
        assertNull(readSnapshot(saved, 4).session)
    }
}
