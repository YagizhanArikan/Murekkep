package com.example.murekkep.timer

internal const val TIMER_MINUTE = 60_000L
internal const val MAX_TIMER_MINUTES = 999
internal const val MAX_COUNTDOWN_MINUTES = 23 * 60 + 59
internal const val MAX_FOCUS_ROUNDS = 99

internal enum class TimerMode { POMODORO, COUNTDOWN }
internal enum class TimerPhase { FOCUS, SHORT_BREAK, LONG_BREAK, COUNTDOWN }
internal enum class TimerStatus { RUNNING, PAUSED, FINISHED }
internal enum class TimerSignal { FINISH }

internal data class TimerSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val rounds: Int = 4,
    val countdownMinutes: Int = 25,
    val autoBreak: Boolean = false,
    val autoFocus: Boolean = false,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val finishAlert: Boolean = true
) {
    fun valid(): Boolean = focusMinutes in 1..MAX_TIMER_MINUTES &&
        shortBreakMinutes in 1..MAX_TIMER_MINUTES && longBreakMinutes in 1..MAX_TIMER_MINUTES &&
        rounds in 1..MAX_FOCUS_ROUNDS && countdownMinutes in 1..MAX_COUNTDOWN_MINUTES

    fun duration(phase: TimerPhase): Long = TIMER_MINUTE * when (phase) {
        TimerPhase.FOCUS -> focusMinutes
        TimerPhase.SHORT_BREAK -> shortBreakMinutes
        TimerPhase.LONG_BREAK -> longBreakMinutes
        TimerPhase.COUNTDOWN -> countdownMinutes
    }
}

internal data class TimerSession(
    val token: String,
    val phase: TimerPhase,
    val status: TimerStatus,
    val durationMillis: Long,
    val completedRounds: Int,
    val deadlineElapsed: Long? = null,
    val pausedRemaining: Long? = null
) {
    fun remaining(now: Long): Long =
        (deadlineElapsed?.minus(now) ?: pausedRemaining ?: 0L).coerceIn(0, durationMillis)

    fun nextWake(): Long? = deadlineElapsed
}

internal data class TimerSnapshot(
    val mode: TimerMode = TimerMode.POMODORO,
    val settings: TimerSettings = TimerSettings(),
    val session: TimerSession? = null
) {
    val active: Boolean get() = session != null && session.status != TimerStatus.FINISHED
}

internal enum class TimerOperation { START, PAUSE, RESUME, STOP, NEXT }

internal data class TimerTransition(
    val snapshot: TimerSnapshot,
    val signal: TimerSignal? = null,
    val signalPhase: TimerPhase? = null
)

internal fun initialPhase(mode: TimerMode): TimerPhase =
    if (mode == TimerMode.POMODORO) TimerPhase.FOCUS else TimerPhase.COUNTDOWN

internal fun nextPhase(session: TimerSession, settings: TimerSettings): TimerPhase? = when (session.phase) {
    TimerPhase.COUNTDOWN -> null
    TimerPhase.FOCUS -> if (session.completedRounds >= settings.rounds) TimerPhase.LONG_BREAK else TimerPhase.SHORT_BREAK
    TimerPhase.SHORT_BREAK, TimerPhase.LONG_BREAK -> TimerPhase.FOCUS
}

internal fun applyTimerOperation(state: TimerSnapshot, command: TimerOperation, now: Long, token: String): TimerSnapshot {
    val current = state.session
    val session = when (command) {
        TimerOperation.START -> if (!state.active) {
            startPhase(initialPhase(state.mode), 0, state.settings, now, token)
        } else current
        TimerOperation.PAUSE -> if (current?.status == TimerStatus.RUNNING) {
            current.copy(
                token = token, status = TimerStatus.PAUSED, deadlineElapsed = null,
                pausedRemaining = current.remaining(now)
            )
        } else current
        TimerOperation.RESUME -> if (current?.status == TimerStatus.PAUSED) {
            current.copy(
                token = token, status = TimerStatus.RUNNING,
                deadlineElapsed = now + current.remaining(now), pausedRemaining = null
            )
        } else current
        TimerOperation.STOP -> null
        TimerOperation.NEXT -> if (current?.status == TimerStatus.FINISHED) {
            nextPhase(current, state.settings)?.let { startPhase(it, current.completedRounds, state.settings, now, token) } ?: current
        } else current
    }
    return state.copy(session = session)
}

internal fun advanceTimer(state: TimerSnapshot, now: Long, token: String): TimerTransition {
    val current = state.session ?: return TimerTransition(state)
    val deadline = current.deadlineElapsed ?: return TimerTransition(state)
    if (now >= deadline) {
        val completed = current.completedRounds + if (current.phase == TimerPhase.FOCUS) 1 else 0
        val finished = current.copy(
            token = token, status = TimerStatus.FINISHED, completedRounds = completed,
            deadlineElapsed = null
        )
        val next = nextPhase(finished, state.settings)
        val auto = when (next) {
            TimerPhase.SHORT_BREAK, TimerPhase.LONG_BREAK -> state.settings.autoBreak
            TimerPhase.FOCUS -> state.settings.autoFocus
            else -> false
        }
        val session = if (auto && next != null) startPhase(next, completed, state.settings, now, token) else finished
        return TimerTransition(state.copy(session = session), TimerSignal.FINISH, current.phase)
    }
    return TimerTransition(state)
}

private fun startPhase(phase: TimerPhase, completed: Int, settings: TimerSettings, now: Long, token: String): TimerSession {
    val duration = settings.duration(phase)
    return TimerSession(
        token, phase, TimerStatus.RUNNING, duration,
        if (phase == TimerPhase.LONG_BREAK || (phase == TimerPhase.FOCUS && completed >= settings.rounds)) 0 else completed,
        deadlineElapsed = now + duration
    )
}
