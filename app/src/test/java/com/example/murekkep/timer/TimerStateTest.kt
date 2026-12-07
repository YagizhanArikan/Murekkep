package com.example.murekkep.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class TimerStateTest {
    @Test
    fun runningPauseAndResumeUseElapsedTimeAndRejectSecondStart() {
        val idle = TimerSnapshot(TimerMode.COUNTDOWN, TimerSettings(countdownMinutes = 1))
        val running = applyTimerOperation(idle, TimerOperation.START, 2_000, "first")
        assertEquals(62_000L, running.session?.deadlineElapsed)
        assertEquals(running, applyTimerOperation(running, TimerOperation.START, 3_000, "duplicate"))
        val paused = applyTimerOperation(running, TimerOperation.PAUSE, 20_000, "paused")
        assertEquals(42_000L, paused.session?.remaining(70_000))
        assertNull(paused.session?.deadlineElapsed)
        val resumed = applyTimerOperation(paused, TimerOperation.RESUME, 90_000, "resumed")
        assertEquals(132_000L, resumed.session?.deadlineElapsed)
        val done = advanceTimer(resumed, 132_000, "finished")
        assertEquals(TimerSignal.FINISH, done.signal)
        assertEquals(TimerStatus.FINISHED, done.snapshot.session?.status)
        assertFalse(done.snapshot.active)
        assertNull(advanceTimer(done.snapshot, 200_000, "duplicate").signal)
        assertNull(applyTimerOperation(done.snapshot, TimerOperation.STOP, 200_000, "stop").session)
    }

    @Test
    fun pomodoroGoesToLongBreakAfterFourWorkPhases() {
        var now = 0L
        var state = applyTimerOperation(TimerSnapshot(), TimerOperation.START, now, "start")
        for (round in 1..4) {
            val work = requireNotNull(state.session)
            assertEquals(TimerPhase.FOCUS, work.phase)
            assertEquals(25 * TIMER_MINUTE, work.remaining(now))
            now += work.durationMillis
            state = advanceTimer(state, now, "finished").snapshot
            assertEquals(round, state.session?.completedRounds)
            assertEquals(TimerStatus.FINISHED, state.session?.status)
            state = applyTimerOperation(state, TimerOperation.NEXT, now, "break")
            val rest = requireNotNull(state.session)
            assertEquals(if (round < 4) TimerPhase.SHORT_BREAK else TimerPhase.LONG_BREAK, rest.phase)
            assertEquals((if (round < 4) 5 else 15) * TIMER_MINUTE, rest.remaining(now))
            now += rest.durationMillis
            state = advanceTimer(state, now, "rest finished").snapshot
            state = applyTimerOperation(state, TimerOperation.NEXT, now, "work")
        }
        assertEquals(0, state.session?.completedRounds)
    }

    @Test
    fun resumeSchedulesOnlyTheFinishAndDoesNotDuplicateIt() {
        val start = applyTimerOperation(
            TimerSnapshot(TimerMode.COUNTDOWN, TimerSettings(countdownMinutes = 4)),
            TimerOperation.START, 0, "start"
        )
        val paused = applyTimerOperation(start, TimerOperation.PAUSE, 30_000, "paused")
        val resumed = applyTimerOperation(paused, TimerOperation.RESUME, 120_000, "resumed")
        assertEquals(330_000L, resumed.session?.nextWake())
        assertEquals(resumed, advanceTimer(resumed, 211_000, "early").snapshot)
        assertNull(advanceTimer(resumed, 211_000, "early").signal)
        val end = advanceTimer(resumed, 330_000, "finish")
        assertEquals(TimerSignal.FINISH, end.signal)
        assertNull(end.snapshot.session?.nextWake())
        assertNull(advanceTimer(end.snapshot, 330_000, "duplicate").signal)
    }

    @Test
    fun optionalAutomaticTransitionsBeginAtDeliveryTime() {
        val settings = TimerSettings(focusMinutes = 1, shortBreakMinutes = 1, autoBreak = true, autoFocus = true)
        val work = applyTimerOperation(TimerSnapshot(settings = settings), TimerOperation.START, 0, "work")
        val delayed = advanceTimer(work, 121_000, "break")
        assertEquals(TimerPhase.FOCUS, delayed.signalPhase)
        assertEquals(TimerPhase.SHORT_BREAK, delayed.snapshot.session?.phase)
        assertEquals(181_000L, delayed.snapshot.session?.deadlineElapsed)
        val next = advanceTimer(delayed.snapshot, 181_000, "next work")
        assertEquals(TimerPhase.FOCUS, next.snapshot.session?.phase)
        assertEquals(241_000L, next.snapshot.session?.deadlineElapsed)
    }
}
